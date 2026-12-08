package com.cementerp.sales;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.cementerp.catalog.entity.Product;
import com.cementerp.catalog.entity.ProductCategory;
import com.cementerp.catalog.service.ProductService;
import com.cementerp.common.exception.BusinessRuleException;
import com.cementerp.common.plant.Plant;
import com.cementerp.common.plant.PlantService;
import com.cementerp.inventory.service.FinishedGoodsStockService;
import com.cementerp.sales.dto.SalesOrderDtos;
import com.cementerp.sales.entity.Customer;
import com.cementerp.sales.entity.SalesOrder;
import com.cementerp.sales.entity.SalesOrderItem;
import com.cementerp.sales.repository.CustomerRepository;
import com.cementerp.sales.repository.SalesDispatchRepository;
import com.cementerp.sales.repository.SalesOrderRepository;
import com.cementerp.sales.service.CustomerService;
import com.cementerp.sales.service.SalesOrderService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SalesOrderServiceTest {

    @Mock private SalesOrderRepository orderRepository;
    @Mock private SalesDispatchRepository dispatchRepository;
    @Mock private CustomerService customerService;
    @Mock private CustomerRepository customerRepository;
    @Mock private PlantService plantService;
    @Mock private ProductService productService;
    @Mock private FinishedGoodsStockService fgStockService;

    private SalesOrderService salesOrderService;
    private Plant plant;
    private Customer customer;
    private Product product;

    @BeforeEach
    void setUp() {
        salesOrderService = new SalesOrderService(
                orderRepository, dispatchRepository, customerService, customerRepository,
                plantService, productService, fgStockService);

        plant = new Plant();
        plant.setCode("PLANT-01");
        plant.setName("Main Plant");

        customer = new Customer();
        customer.setName("Deshmukh Builders");
        customer.setActive(true);

        ProductCategory cat = new ProductCategory();
        cat.setName("Solid Blocks");

        product = new Product();
        product.setCategory(cat);
        product.setSku("BLK-6IN");
        product.setName("6-Inch Solid Block");
        product.setUnit("PCS");
        product.setSellingPrice(new BigDecimal("40.00"));
        product.setActive(true);
    }

    @Test
    void shouldReserveStockOnReserveDispatchOrderCreation() {
        when(plantService.getDefaultPlantOrThrow()).thenReturn(plant);
        when(customerService.getOrThrow(1L)).thenReturn(customer);
        when(productService.getEntityOrThrow(10L)).thenReturn(product);
        when(orderRepository.countByOrderDate(any())).thenReturn(0L);
        when(orderRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        when(orderRepository.findWithDetailsById(any())).thenAnswer(inv -> {
            SalesOrder stub = new SalesOrder();
            stub.setPlant(plant);
            stub.setCustomer(customer);
            stub.setOrderNo("SO-20261125-0001");
            stub.setOrderDate(LocalDate.of(2026, 11, 25));
            stub.setOrderMode(SalesOrder.OrderMode.RESERVE_DISPATCH);
            stub.setStatus(SalesOrder.Status.CONFIRMED);
            return Optional.of(stub);
        });
        when(dispatchRepository.findAllBySalesOrderIdOrderByCreatedAtDesc(any())).thenReturn(List.of());

        salesOrderService.createOrder(null, new SalesOrderDtos.CreateSalesOrderRequest(
                null, 1L, LocalDate.of(2026, 11, 25), SalesOrder.OrderMode.RESERVE_DISPATCH,
                BigDecimal.ZERO, BigDecimal.ZERO, null, null, null,
                List.of(new SalesOrderDtos.CreateOrderItemRequest(10L, 500, new BigDecimal("40.00")))));

        verify(fgStockService).reserveForSales(eq(plant), eq(product), eq(500), any(), eq("SO-20261125-0001"));
        verify(fgStockService, never()).directDeductForSale(any(), any(), anyInt(), any(), any());
    }

    @Test
    void shouldDeductImmediatelyOnDirectSaleOrderCreation() {
        when(plantService.getDefaultPlantOrThrow()).thenReturn(plant);
        when(customerService.getOrThrow(1L)).thenReturn(customer);
        when(productService.getEntityOrThrow(10L)).thenReturn(product);
        when(orderRepository.countByOrderDate(any())).thenReturn(0L);
        when(dispatchRepository.countByDispatchDate(any())).thenReturn(0L);
        when(orderRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        when(dispatchRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        when(fgStockService.directDeductForSale(any(), any(), eq(200), any(), any()))
                .thenReturn(new BigDecimal("22.0000"));
        when(orderRepository.findWithDetailsById(any())).thenAnswer(inv -> {
            SalesOrder stub = new SalesOrder();
            stub.setPlant(plant);
            stub.setCustomer(customer);
            stub.setOrderNo("SO-20261125-0001");
            stub.setOrderDate(LocalDate.of(2026, 11, 25));
            stub.setOrderMode(SalesOrder.OrderMode.DIRECT_SALE);
            stub.setStatus(SalesOrder.Status.DISPATCHED);
            return Optional.of(stub);
        });
        when(dispatchRepository.findAllBySalesOrderIdOrderByCreatedAtDesc(any())).thenReturn(List.of());

        salesOrderService.createOrder(null, new SalesOrderDtos.CreateSalesOrderRequest(
                null, 1L, LocalDate.of(2026, 11, 25), SalesOrder.OrderMode.DIRECT_SALE,
                BigDecimal.ZERO, BigDecimal.ZERO, "MH12AB1234", "Raju", null,
                List.of(new SalesOrderDtos.CreateOrderItemRequest(10L, 200, new BigDecimal("40.00")))));

        verify(fgStockService).directDeductForSale(eq(plant), eq(product), eq(200), any(), eq("DSP-20261125-0001"));
        assertThat(customer.getOutstandingBalance()).isEqualByComparingTo("8000.00");
    }

    @Test
    void shouldRejectOverDispatchBeyondRemainingOrderQty() {
        SalesOrder order = new SalesOrder();
        order.setPlant(plant);
        order.setCustomer(customer);
        order.setOrderNo("SO-20261125-0001");
        order.setStatus(SalesOrder.Status.PARTIALLY_DISPATCHED);

        SalesOrderItem item = mock(SalesOrderItem.class);
        when(item.getId()).thenReturn(99L);
        when(item.getProduct()).thenReturn(product);
        when(item.getRemainingQty()).thenReturn(100);
        order.getItems().add(item);

        when(orderRepository.findForUpdateById(1L)).thenReturn(Optional.of(order));
        when(dispatchRepository.countByDispatchDate(any())).thenReturn(0L);
        when(dispatchRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThatThrownBy(() -> salesOrderService.recordDispatch(
                1L,
                new SalesOrderDtos.RecordDispatchRequest(
                        LocalDate.of(2026, 11, 25), "MH12", null, null,
                        List.of(new SalesOrderDtos.DispatchItemRequest(99L, 150)))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("only 100 remaining");
    }
}
