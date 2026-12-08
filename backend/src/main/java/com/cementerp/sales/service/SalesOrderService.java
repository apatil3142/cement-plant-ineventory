package com.cementerp.sales.service;

import com.cementerp.catalog.entity.Product;
import com.cementerp.catalog.service.ProductService;
import com.cementerp.common.exception.BusinessRuleException;
import com.cementerp.common.exception.ResourceNotFoundException;
import com.cementerp.common.pagination.PagedResponse;
import com.cementerp.common.plant.Plant;
import com.cementerp.common.plant.PlantService;
import com.cementerp.inventory.service.FinishedGoodsStockService;
import com.cementerp.sales.dto.SalesOrderDtos;
import com.cementerp.sales.entity.Customer;
import com.cementerp.sales.entity.SalesDispatch;
import com.cementerp.sales.entity.SalesDispatchItem;
import com.cementerp.sales.entity.SalesOrder;
import com.cementerp.sales.entity.SalesOrderItem;
import com.cementerp.sales.repository.CustomerRepository;
import com.cementerp.sales.repository.SalesDispatchRepository;
import com.cementerp.sales.repository.SalesOrderRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SalesOrderService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final SalesOrderRepository orderRepository;
    private final SalesDispatchRepository dispatchRepository;
    private final CustomerService customerService;
    private final CustomerRepository customerRepository;
    private final PlantService plantService;
    private final ProductService productService;
    private final FinishedGoodsStockService fgStockService;

    public SalesOrderService(
            SalesOrderRepository orderRepository,
            SalesDispatchRepository dispatchRepository,
            CustomerService customerService,
            CustomerRepository customerRepository,
            PlantService plantService,
            ProductService productService,
            FinishedGoodsStockService fgStockService) {
        this.orderRepository = orderRepository;
        this.dispatchRepository = dispatchRepository;
        this.customerService = customerService;
        this.customerRepository = customerRepository;
        this.plantService = plantService;
        this.productService = productService;
        this.fgStockService = fgStockService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<SalesOrderDtos.SalesOrderSummaryDto> listOrders(
            Long plantId, SalesOrder.Status status, Long customerId, String search, Pageable pageable) {
        Plant plant = resolvePlant(plantId);
        return PagedResponse.from(
                orderRepository.searchByPlant(plant.getId(), status, customerId, search, pageable)
                        .map(SalesOrderDtos.SalesOrderSummaryDto::from));
    }

    @Transactional(readOnly = true)
    public SalesOrderDtos.SalesOrderDetailDto getOrderDetail(Long orderId) {
        SalesOrder order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("SalesOrder", orderId));
        List<SalesOrderDtos.DispatchDto> dispatches = dispatchRepository
                .findAllBySalesOrderIdOrderByCreatedAtDesc(orderId).stream()
                .map(SalesOrderDtos.DispatchDto::from)
                .toList();

        return new SalesOrderDtos.SalesOrderDetailDto(
                SalesOrderDtos.SalesOrderSummaryDto.from(order),
                order.getNotes(),
                order.getItems().stream().map(SalesOrderDtos.SalesOrderItemDto::from).toList(),
                dispatches);
    }

    @Transactional
    public SalesOrderDtos.SalesOrderDetailDto createOrder(
            Long headerPlantId, SalesOrderDtos.CreateSalesOrderRequest req) {
        Plant plant = resolvePlant(req.plantId() != null ? req.plantId() : headerPlantId);
        Customer customer = customerService.getOrThrow(req.customerId());
        if (!customer.isActive()) {
            throw new BusinessRuleException("CUSTOMER_INACTIVE", "Customer is inactive: " + customer.getName());
        }

        // Sort by productId ascending to guarantee deadlock-free pessimistic locking
        List<SalesOrderDtos.CreateOrderItemRequest> sortedItems = req.items().stream()
                .sorted(Comparator.comparing(SalesOrderDtos.CreateOrderItemRequest::productId))
                .toList();

        SalesOrder order = new SalesOrder();
        order.setPlant(plant);
        order.setCustomer(customer);
        order.setOrderNo(generateOrderNo(req.orderDate()));
        order.setOrderDate(req.orderDate());
        order.setOrderMode(req.orderMode());
        order.setNotes(blankToNull(req.notes()));

        BigDecimal subtotal = BigDecimal.ZERO;
        for (SalesOrderDtos.CreateOrderItemRequest itemReq : sortedItems) {
            Product product = productService.getEntityOrThrow(itemReq.productId());
            if (!product.isActive()) {
                throw new BusinessRuleException("PRODUCT_INACTIVE", "Product is inactive: " + product.getSku());
            }
            BigDecimal price = (itemReq.unitPrice() != null ? itemReq.unitPrice() : product.getSellingPrice())
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = price.multiply(BigDecimal.valueOf(itemReq.orderedQty())).setScale(2, RoundingMode.HALF_UP);

            SalesOrderItem item = new SalesOrderItem();
            item.setProduct(product);
            item.setOrderedQty(itemReq.orderedQty());
            item.setUnitPrice(price);
            item.setLineTotal(lineTotal);
            order.addItem(item);

            subtotal = subtotal.add(lineTotal);
        }

        BigDecimal discount = req.discountAmount() != null
                ? req.discountAmount().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        if (discount.compareTo(subtotal) > 0) {
            throw new BusinessRuleException("INVALID_DISCOUNT", "Discount cannot exceed order subtotal");
        }
        BigDecimal freight = req.freightAmount() != null
                ? req.freightAmount().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal grandTotal = subtotal.subtract(discount).add(freight).setScale(2, RoundingMode.HALF_UP);

        order.setSubtotal(subtotal.setScale(2, RoundingMode.HALF_UP));
        order.setDiscountAmount(discount);
        order.setFreightAmount(freight);
        order.setGrandTotal(grandTotal);
        order.setStatus(req.orderMode() == SalesOrder.OrderMode.DIRECT_SALE
                ? SalesOrder.Status.DISPATCHED
                : SalesOrder.Status.CONFIRMED);

        SalesOrder savedOrder = orderRepository.saveAndFlush(order);

        if (req.orderMode() == SalesOrder.OrderMode.RESERVE_DISPATCH) {
            for (SalesOrderItem item : savedOrder.getItems()) {
                fgStockService.reserveForSales(
                        plant, item.getProduct(), item.getOrderedQty(), savedOrder.getId(), savedOrder.getOrderNo());
            }
        } else {
            // Quick Direct Sale: atomically deduct available stock & record immediate dispatch
            SalesDispatch dispatch = new SalesDispatch();
            dispatch.setSalesOrder(savedOrder);
            dispatch.setDispatchNo(generateDispatchNo(req.orderDate()));
            dispatch.setDispatchDate(req.orderDate());
            dispatch.setVehicleNo(blankToNull(req.vehicleNo()));
            dispatch.setDriverName(blankToNull(req.driverName()));
            dispatch.setNotes("Direct sale immediate dispatch");
            dispatch.setCreatedBy(currentUsername());
            SalesDispatch savedDispatch = dispatchRepository.saveAndFlush(dispatch);

            for (SalesOrderItem item : savedOrder.getItems()) {
                BigDecimal cogs = fgStockService.directDeductForSale(
                        plant, item.getProduct(), item.getOrderedQty(), savedDispatch.getId(), savedDispatch.getDispatchNo());
                item.setDispatchedQty(item.getOrderedQty());
                item.setUnitCogsSnapshot(cogs);

                SalesDispatchItem dItem = new SalesDispatchItem();
                dItem.setSalesOrderItem(item);
                dItem.setProduct(item.getProduct());
                dItem.setDispatchedQty(item.getOrderedQty());
                dItem.setUnitCogsSnapshot(cogs);
                savedDispatch.addItem(dItem);
            }
            dispatchRepository.save(savedDispatch);
            orderRepository.save(savedOrder);

            customer.setOutstandingBalance(customer.getOutstandingBalance().add(grandTotal));
            customerRepository.save(customer);
        }

        return getOrderDetail(savedOrder.getId());
    }

    @Transactional
    public SalesOrderDtos.SalesOrderDetailDto recordDispatch(
            Long orderId, SalesOrderDtos.RecordDispatchRequest req) {
        SalesOrder order = orderRepository.findForUpdateById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("SalesOrder", orderId));

        if (order.getStatus() != SalesOrder.Status.CONFIRMED
                && order.getStatus() != SalesOrder.Status.PARTIALLY_DISPATCHED) {
            throw new BusinessRuleException("ORDER_NOT_DISPATCHABLE", "Order cannot be dispatched in status: " + order.getStatus());
        }

        Map<Long, SalesOrderItem> itemMap = order.getItems().stream()
                .collect(Collectors.toMap(SalesOrderItem::getId, Function.identity()));

        // Validate & sort by productId ascending for deadlock-free row locking
        List<SalesOrderDtos.DispatchItemRequest> sortedReqs = req.items().stream()
                .sorted(Comparator.comparing(ir -> {
                    SalesOrderItem soi = itemMap.get(ir.salesOrderItemId());
                    if (soi == null) {
                        throw new BusinessRuleException("INVALID_ORDER_ITEM", "Order item not found on this order: " + ir.salesOrderItemId());
                    }
                    return soi.getProduct().getId();
                }))
                .toList();

        SalesDispatch dispatch = new SalesDispatch();
        dispatch.setSalesOrder(order);
        dispatch.setDispatchNo(generateDispatchNo(req.dispatchDate()));
        dispatch.setDispatchDate(req.dispatchDate());
        dispatch.setVehicleNo(blankToNull(req.vehicleNo()));
        dispatch.setDriverName(blankToNull(req.driverName()));
        dispatch.setNotes(blankToNull(req.notes()));
        dispatch.setCreatedBy(currentUsername());
        SalesDispatch savedDispatch = dispatchRepository.saveAndFlush(dispatch);

        BigDecimal dispatchedValue = BigDecimal.ZERO;
        for (SalesOrderDtos.DispatchItemRequest dReq : sortedReqs) {
            SalesOrderItem soi = itemMap.get(dReq.salesOrderItemId());
            if (dReq.dispatchQty() > soi.getRemainingQty()) {
                throw new BusinessRuleException(
                        "OVER_DISPATCH",
                        "Cannot dispatch %d of %s; only %d remaining"
                                .formatted(dReq.dispatchQty(), soi.getProduct().getName(), soi.getRemainingQty()));
            }

            BigDecimal cogs = fgStockService.deductReservedForDispatch(
                    order.getPlant(), soi.getProduct(), dReq.dispatchQty(), savedDispatch.getId(), savedDispatch.getDispatchNo());

            soi.setDispatchedQty(soi.getDispatchedQty() + dReq.dispatchQty());
            soi.setUnitCogsSnapshot(cogs);

            SalesDispatchItem dItem = new SalesDispatchItem();
            dItem.setSalesOrderItem(soi);
            dItem.setProduct(soi.getProduct());
            dItem.setDispatchedQty(dReq.dispatchQty());
            dItem.setUnitCogsSnapshot(cogs);
            savedDispatch.addItem(dItem);

            dispatchedValue = dispatchedValue.add(
                    soi.getUnitPrice().multiply(BigDecimal.valueOf(dReq.dispatchQty())).setScale(2, RoundingMode.HALF_UP));
        }

        boolean allDispatched = order.getItems().stream().allMatch(i -> i.getRemainingQty() == 0);
        order.setStatus(allDispatched ? SalesOrder.Status.DISPATCHED : SalesOrder.Status.PARTIALLY_DISPATCHED);

        dispatchRepository.save(savedDispatch);
        orderRepository.save(order);

        Customer customer = order.getCustomer();
        customer.setOutstandingBalance(customer.getOutstandingBalance().add(dispatchedValue));
        customerRepository.save(customer);

        return getOrderDetail(order.getId());
    }

    @Transactional
    public SalesOrderDtos.SalesOrderDetailDto cancelOrder(Long orderId) {
        SalesOrder order = orderRepository.findForUpdateById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("SalesOrder", orderId));

        if (order.getStatus() != SalesOrder.Status.CONFIRMED) {
            throw new BusinessRuleException(
                    "CANNOT_CANCEL_ORDER",
                    "Only CONFIRMED orders with zero dispatched trips can be cancelled");
        }
        boolean anyDispatched = order.getItems().stream().anyMatch(i -> i.getDispatchedQty() > 0);
        if (anyDispatched) {
            throw new BusinessRuleException("ALREADY_DISPATCHED", "Cannot cancel an order that already has dispatched trips");
        }

        List<SalesOrderItem> sortedItems = order.getItems().stream()
                .sorted(Comparator.comparing(i -> i.getProduct().getId()))
                .toList();
        for (SalesOrderItem item : sortedItems) {
            fgStockService.releaseSalesReservation(
                    order.getPlant(), item.getProduct(), item.getOrderedQty(), order.getId(), order.getOrderNo());
        }

        order.setStatus(SalesOrder.Status.CANCELLED);
        orderRepository.save(order);
        return getOrderDetail(order.getId());
    }

    private String generateOrderNo(LocalDate date) {
        long seq = orderRepository.countByOrderDate(date) + 1;
        return "SO-" + DATE_FMT.format(date) + "-" + String.format("%04d", seq);
    }

    private String generateDispatchNo(LocalDate date) {
        long seq = dispatchRepository.countByDispatchDate(date) + 1;
        return "DSP-" + DATE_FMT.format(date) + "-" + String.format("%04d", seq);
    }

    private Plant resolvePlant(Long plantId) {
        return plantId != null ? plantService.getActivePlantOrThrow(plantId) : plantService.getDefaultPlantOrThrow();
    }

    private String blankToNull(String val) {
        return val == null || val.isBlank() ? null : val.trim();
    }

    private String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated() && auth.getName() != null ? auth.getName() : "system";
    }
}
