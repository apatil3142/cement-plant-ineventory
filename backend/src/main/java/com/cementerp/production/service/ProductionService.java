package com.cementerp.production.service;

import com.cementerp.catalog.dto.CatalogDtos;
import com.cementerp.catalog.entity.Product;
import com.cementerp.catalog.service.ProductService;
import com.cementerp.common.exception.BusinessRuleException;
import com.cementerp.common.exception.ResourceNotFoundException;
import com.cementerp.common.pagination.PagedResponse;
import com.cementerp.common.plant.Plant;
import com.cementerp.common.plant.PlantService;
import com.cementerp.inventory.service.FinishedGoodsStockService;
import com.cementerp.mold.entity.Mold;
import com.cementerp.mold.service.MoldService;
import com.cementerp.production.dto.ProductionDtos;
import com.cementerp.production.entity.MaterialConsumption;
import com.cementerp.production.entity.ProductionBatch;
import com.cementerp.production.entity.ProductionOrder;
import com.cementerp.production.repository.MaterialConsumptionRepository;
import com.cementerp.production.repository.ProductionBatchRepository;
import com.cementerp.production.repository.ProductionOrderRepository;
import com.cementerp.rawmaterial.entity.RawMaterial;
import com.cementerp.rawmaterial.entity.RawMaterialTransaction;
import com.cementerp.rawmaterial.service.RawMaterialService;
import com.cementerp.rawmaterial.service.RawMaterialStockService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductionService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final ProductionOrderRepository orderRepository;
    private final ProductionBatchRepository batchRepository;
    private final MaterialConsumptionRepository consumptionRepository;
    private final PlantService plantService;
    private final ProductService productService;
    private final MoldService moldService;
    private final RawMaterialService rawMaterialService;
    private final RawMaterialStockService rawMaterialStockService;
    private final FinishedGoodsStockService finishedGoodsStockService;

    public ProductionService(
            ProductionOrderRepository orderRepository,
            ProductionBatchRepository batchRepository,
            MaterialConsumptionRepository consumptionRepository,
            PlantService plantService,
            ProductService productService,
            MoldService moldService,
            RawMaterialService rawMaterialService,
            RawMaterialStockService rawMaterialStockService,
            FinishedGoodsStockService finishedGoodsStockService) {
        this.orderRepository = orderRepository;
        this.batchRepository = batchRepository;
        this.consumptionRepository = consumptionRepository;
        this.plantService = plantService;
        this.productService = productService;
        this.moldService = moldService;
        this.rawMaterialService = rawMaterialService;
        this.rawMaterialStockService = rawMaterialStockService;
        this.finishedGoodsStockService = finishedGoodsStockService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<ProductionDtos.OrderSummaryDto> listOrders(
            Long plantId, ProductionOrder.Status status, String search, Pageable pageable) {
        Plant plant = resolvePlant(plantId);
        Page<ProductionOrder> page = orderRepository.searchByPlant(plant.getId(), status, search, pageable);

        List<Long> orderIds = page.getContent().stream().map(ProductionOrder::getId).toList();
        Map<Long, ProductionBatch> batchByOrder = orderIds.isEmpty()
                ? Map.of()
                : batchRepository.findAllByProductionOrderIdIn(orderIds).stream()
                        .collect(Collectors.toMap(
                                b -> b.getProductionOrder().getId(),
                                Function.identity(),
                                (first, second) -> first));

        Page<ProductionDtos.OrderSummaryDto> dtoPage = page.map(
                order -> ProductionDtos.OrderSummaryDto.from(order, batchByOrder.get(order.getId())));
        return PagedResponse.from(dtoPage);
    }

    @Transactional(readOnly = true)
    public ProductionDtos.OrderDetailDto getOrderDetail(Long orderId) {
        ProductionOrder order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("ProductionOrder", orderId));
        ProductionBatch batch = batchRepository.findFirstByProductionOrderIdOrderByIdAsc(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("ProductionBatch for order", orderId));

        List<ProductionDtos.BomRequirementDto> bomRequirements = computeBomRequirements(
                order.getProduct().getId(), order.getPlannedQty());
        List<ProductionDtos.MaterialConsumptionDto> consumptions = consumptionRepository
                .findAllByProductionBatchIdOrderByIdAsc(batch.getId()).stream()
                .map(ProductionDtos.MaterialConsumptionDto::from)
                .toList();

        return new ProductionDtos.OrderDetailDto(
                ProductionDtos.OrderSummaryDto.from(order, batch),
                order.getNotes(),
                bomRequirements,
                consumptions);
    }

    @Transactional
    public ProductionDtos.OrderDetailDto createOrder(Long headerPlantId, ProductionDtos.CreateOrderRequest req) {
        Plant plant = resolvePlant(req.plantId() != null ? req.plantId() : headerPlantId);
        Product product = productService.getEntityOrThrow(req.productId());
        if (!product.isActive()) {
            throw new BusinessRuleException("PRODUCT_INACTIVE", "Product is inactive: " + product.getSku());
        }

        Mold mold = moldService.validateCompatibleAndReady(req.moldId(), product.getId(), plant.getId());

        boolean conflict = orderRepository.existsByMoldIdAndProductionDateAndShiftAndStatusNot(
                mold.getId(), req.productionDate(), req.shift(), ProductionOrder.Status.CANCELLED);
        if (conflict) {
            throw new BusinessRuleException(
                    HttpStatus.CONFLICT,
                    "MOLD_SHIFT_CONFLICT",
                    "Mold %s is already booked on %s for %s shift".formatted(mold.getMoldCode(), req.productionDate(), req.shift()));
        }

        long seq = orderRepository.countByProductionDate(req.productionDate()) + 1;
        String datePart = DATE_FMT.format(req.productionDate());
        String seqPart = String.format("%04d", seq);

        ProductionOrder order = new ProductionOrder();
        order.setPlant(plant);
        order.setOrderNo("PRD-" + datePart + "-" + seqPart);
        order.setProduct(product);
        order.setMold(mold);
        order.setPlannedQty(req.plannedQty());
        order.setProductionDate(req.productionDate());
        order.setShift(req.shift());
        order.setStatus(ProductionOrder.Status.IN_PROGRESS);
        order.setNotes(req.notes() != null && !req.notes().isBlank() ? req.notes().trim() : null);
        ProductionOrder savedOrder = orderRepository.saveAndFlush(order);

        ProductionBatch batch = new ProductionBatch();
        batch.setProductionOrder(savedOrder);
        batch.setBatchNo("BAT-" + datePart + "-" + seqPart);
        batch.setApprovalStatus(ProductionBatch.ApprovalStatus.IN_PROGRESS);
        batchRepository.saveAndFlush(batch);

        return getOrderDetail(savedOrder.getId());
    }

    @Transactional
    public ProductionDtos.OrderDetailDto recordConsumption(
            Long orderId, ProductionDtos.RecordConsumptionRequest req) {
        ProductionBatch batch = batchRepository.findForUpdateByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("ProductionOrder", orderId));
        ProductionOrder order = batch.getProductionOrder();

        if (order.getStatus() != ProductionOrder.Status.IN_PROGRESS) {
            throw new BusinessRuleException(
                    "ORDER_NOT_IN_PROGRESS",
                    "Raw material consumption can only be recorded while order is IN_PROGRESS");
        }

        Map<Long, BigDecimal> bomPlannedMap = computeBomRequirements(order.getProduct().getId(), order.getPlannedQty())
                .stream()
                .collect(Collectors.toMap(
                        ProductionDtos.BomRequirementDto::rawMaterialId,
                        ProductionDtos.BomRequirementDto::plannedQty));

        // Sort by rawMaterialId ascending to prevent cross-transaction deadlocks
        List<ProductionDtos.ConsumptionItemRequest> sortedItems = req.items().stream()
                .sorted(Comparator.comparing(ProductionDtos.ConsumptionItemRequest::rawMaterialId))
                .toList();

        BigDecimal addedMaterialCost = BigDecimal.ZERO;
        for (ProductionDtos.ConsumptionItemRequest itemReq : sortedItems) {
            RawMaterial rm = rawMaterialService.getEntityOrThrow(itemReq.rawMaterialId());
            BigDecimal actualQty = itemReq.actualQty().setScale(4, RoundingMode.HALF_UP);
            BigDecimal plannedQty = itemReq.plannedQty() != null
                    ? itemReq.plannedQty().setScale(4, RoundingMode.HALF_UP)
                    : bomPlannedMap.getOrDefault(rm.getId(), BigDecimal.ZERO);

            BigDecimal unitCostSnapshot = rawMaterialStockService.deductStock(
                    order.getPlant(),
                    rm,
                    actualQty,
                    RawMaterialTransaction.TxnType.CONSUMPTION_OUT,
                    "PRODUCTION_BATCH",
                    batch.getId(),
                    "Production %s (%s)".formatted(order.getOrderNo(), batch.getBatchNo()));

            BigDecimal lineCost = actualQty.multiply(unitCostSnapshot).setScale(2, RoundingMode.HALF_UP);

            MaterialConsumption consumption = new MaterialConsumption();
            consumption.setProductionBatch(batch);
            consumption.setRawMaterial(rm);
            consumption.setPlannedQty(plannedQty);
            consumption.setActualQty(actualQty);
            consumption.setUnitCostSnapshot(unitCostSnapshot);
            consumption.setTotalCost(lineCost);
            consumptionRepository.save(consumption);

            addedMaterialCost = addedMaterialCost.add(lineCost);
        }

        batch.setMaterialCost(batch.getMaterialCost().add(addedMaterialCost).setScale(2, RoundingMode.HALF_UP));
        recalculateUnitCost(batch);
        batchRepository.save(batch);

        return getOrderDetail(orderId);
    }

    @Transactional
    public ProductionDtos.OrderDetailDto submitOutputForApproval(
            Long orderId, ProductionDtos.SubmitOutputRequest req) {
        ProductionBatch batch = batchRepository.findForUpdateByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("ProductionOrder", orderId));
        ProductionOrder order = batch.getProductionOrder();

        if (order.getStatus() != ProductionOrder.Status.IN_PROGRESS) {
            throw new BusinessRuleException("INVALID_STATUS", "Only IN_PROGRESS orders can be submitted for approval");
        }
        int totalMolded = req.goodQty() + req.defectiveQty() + req.wastageQty();
        if (totalMolded <= 0) {
            throw new BusinessRuleException("INVALID_OUTPUT", "Total produced units (good + defective + wastage) must be greater than zero");
        }

        batch.setGoodQty(req.goodQty());
        batch.setDefectiveQty(req.defectiveQty());
        batch.setWastageQty(req.wastageQty());
        batch.setOverheadCost(req.overheadCost() != null
                ? req.overheadCost().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        recalculateUnitCost(batch);
        batch.setRejectionReason(null);
        batch.setApprovalStatus(ProductionBatch.ApprovalStatus.PENDING_APPROVAL);

        order.setStatus(ProductionOrder.Status.PENDING_APPROVAL);
        batchRepository.save(batch);
        orderRepository.save(order);

        return getOrderDetail(orderId);
    }

    @Transactional
    public ProductionDtos.OrderDetailDto approveOrder(Long orderId, String approverUsername) {
        ProductionBatch batch = batchRepository.findForUpdateByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("ProductionOrder", orderId));
        ProductionOrder order = batch.getProductionOrder();

        if (order.getStatus() != ProductionOrder.Status.PENDING_APPROVAL
                || batch.getApprovalStatus() != ProductionBatch.ApprovalStatus.PENDING_APPROVAL) {
            throw new BusinessRuleException("NOT_PENDING_APPROVAL", "Production batch must be PENDING_APPROVAL before approval");
        }
        if (batch.getTotalMoldedQty() <= 0) {
            throw new BusinessRuleException("INVALID_OUTPUT", "Batch has no recorded output units");
        }

        recalculateUnitCost(batch);

        Product product = order.getProduct();
        LocalDate curingReady = product.getCuringDays() > 0
                ? order.getProductionDate().plusDays(product.getCuringDays())
                : order.getProductionDate();

        batch.setApprovalStatus(ProductionBatch.ApprovalStatus.APPROVED);
        batch.setApprovedBy(approverUsername);
        batch.setApprovedAt(Instant.now());
        batch.setCuringReadyDate(curingReady);
        order.setStatus(ProductionOrder.Status.APPROVED);

        batchRepository.save(batch);
        orderRepository.save(order);

        // Credit Finished Goods Stock (curing_qty if curing_days > 0, else available_qty)
        if (batch.getGoodQty() > 0) {
            finishedGoodsStockService.creditFromProduction(
                    order.getPlant(),
                    product,
                    batch.getGoodQty(),
                    batch.getUnitCost(),
                    batch.getId(),
                    batch.getBatchNo());
        }

        // Record mold cycle usage across all molded blocks (good + defective + wastage)
        moldService.recordBatchUsage(
                order.getMold().getId(),
                batch.getId(),
                batch.getTotalMoldedQty(),
                order.getProductionDate(),
                order.getShift().name(),
                batch.getBatchNo());

        return getOrderDetail(orderId);
    }

    @Transactional
    public ProductionDtos.OrderDetailDto returnForCorrection(Long orderId, String reason) {
        ProductionBatch batch = batchRepository.findForUpdateByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("ProductionOrder", orderId));
        ProductionOrder order = batch.getProductionOrder();

        if (order.getStatus() != ProductionOrder.Status.PENDING_APPROVAL) {
            throw new BusinessRuleException("NOT_PENDING_APPROVAL", "Only PENDING_APPROVAL orders can be returned for correction");
        }

        batch.setApprovalStatus(ProductionBatch.ApprovalStatus.IN_PROGRESS);
        batch.setRejectionReason(reason.trim());
        order.setStatus(ProductionOrder.Status.IN_PROGRESS);
        batchRepository.save(batch);
        orderRepository.save(order);

        return getOrderDetail(orderId);
    }

    private void recalculateUnitCost(ProductionBatch batch) {
        BigDecimal totalCost = batch.getMaterialCost().add(batch.getOverheadCost());
        if (batch.getGoodQty() > 0) {
            batch.setUnitCost(totalCost.divide(BigDecimal.valueOf(batch.getGoodQty()), 4, RoundingMode.HALF_UP));
        } else {
            batch.setUnitCost(BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP));
        }
    }

    private List<ProductionDtos.BomRequirementDto> computeBomRequirements(Long productId, int plannedQty) {
        List<CatalogDtos.BomItemDto> bomItems = productService.getBom(productId);
        return bomItems.stream()
                .map(b -> new ProductionDtos.BomRequirementDto(
                        b.rawMaterialId(),
                        b.rawMaterialCode(),
                        b.rawMaterialName(),
                        b.baseUnit(),
                        b.qtyPerUnit(),
                        b.qtyPerUnit().multiply(BigDecimal.valueOf(plannedQty)).setScale(4, RoundingMode.HALF_UP)))
                .toList();
    }

    private Plant resolvePlant(Long plantId) {
        return plantId != null ? plantService.getActivePlantOrThrow(plantId) : plantService.getDefaultPlantOrThrow();
    }
}
