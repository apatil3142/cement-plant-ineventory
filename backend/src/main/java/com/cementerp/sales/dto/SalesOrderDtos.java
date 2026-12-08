package com.cementerp.sales.dto;

import com.cementerp.sales.entity.SalesDispatch;
import com.cementerp.sales.entity.SalesDispatchItem;
import com.cementerp.sales.entity.SalesOrder;
import com.cementerp.sales.entity.SalesOrderItem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class SalesOrderDtos {
    private SalesOrderDtos() {}

    public record CreateOrderItemRequest(
            @NotNull Long productId,
            @NotNull @Min(1) Integer orderedQty,
            @DecimalMin("0.00") BigDecimal unitPrice) {}

    public record CreateSalesOrderRequest(
            Long plantId,
            @NotNull Long customerId,
            @NotNull LocalDate orderDate,
            @NotNull SalesOrder.OrderMode orderMode,
            @DecimalMin("0.00") BigDecimal discountAmount,
            @DecimalMin("0.00") BigDecimal freightAmount,
            @Size(max = 50) String vehicleNo,
            @Size(max = 100) String driverName,
            @Size(max = 500) String notes,
            @NotEmpty @Valid List<CreateOrderItemRequest> items) {}

    public record DispatchItemRequest(
            @NotNull Long salesOrderItemId,
            @NotNull @Min(1) Integer dispatchQty) {}

    public record RecordDispatchRequest(
            @NotNull LocalDate dispatchDate,
            @Size(max = 50) String vehicleNo,
            @Size(max = 100) String driverName,
            @Size(max = 300) String notes,
            @NotEmpty @Valid List<DispatchItemRequest> items) {}

    public record SalesOrderItemDto(
            Long id,
            Long productId,
            String productSku,
            String productName,
            String unit,
            int orderedQty,
            int dispatchedQty,
            int remainingQty,
            BigDecimal unitPrice,
            BigDecimal unitCogsSnapshot,
            BigDecimal lineTotal) {

        public static SalesOrderItemDto from(SalesOrderItem i) {
            return new SalesOrderItemDto(
                    i.getId(),
                    i.getProduct().getId(),
                    i.getProduct().getSku(),
                    i.getProduct().getName(),
                    i.getProduct().getUnit(),
                    i.getOrderedQty(),
                    i.getDispatchedQty(),
                    i.getRemainingQty(),
                    i.getUnitPrice(),
                    i.getUnitCogsSnapshot(),
                    i.getLineTotal());
        }
    }

    public record DispatchItemDto(
            Long id,
            Long productId,
            String productSku,
            String productName,
            int dispatchedQty,
            BigDecimal unitCogsSnapshot) {

        public static DispatchItemDto from(SalesDispatchItem i) {
            return new DispatchItemDto(
                    i.getId(),
                    i.getProduct().getId(),
                    i.getProduct().getSku(),
                    i.getProduct().getName(),
                    i.getDispatchedQty(),
                    i.getUnitCogsSnapshot());
        }
    }

    public record DispatchDto(
            Long id,
            String dispatchNo,
            LocalDate dispatchDate,
            String vehicleNo,
            String driverName,
            String notes,
            Instant createdAt,
            String createdBy,
            List<DispatchItemDto> items) {

        public static DispatchDto from(SalesDispatch d) {
            return new DispatchDto(
                    d.getId(),
                    d.getDispatchNo(),
                    d.getDispatchDate(),
                    d.getVehicleNo(),
                    d.getDriverName(),
                    d.getNotes(),
                    d.getCreatedAt(),
                    d.getCreatedBy(),
                    d.getItems().stream().map(DispatchItemDto::from).toList());
        }
    }

    public record SalesOrderSummaryDto(
            Long id,
            String orderNo,
            LocalDate orderDate,
            Long customerId,
            String customerName,
            SalesOrder.OrderMode orderMode,
            int totalOrderedQty,
            int totalDispatchedQty,
            BigDecimal subtotal,
            BigDecimal discountAmount,
            BigDecimal freightAmount,
            BigDecimal grandTotal,
            SalesOrder.Status status,
            Instant createdAt,
            String createdBy) {

        public static SalesOrderSummaryDto from(SalesOrder o) {
            int ordered = o.getItems().stream().mapToInt(SalesOrderItem::getOrderedQty).sum();
            int dispatched = o.getItems().stream().mapToInt(SalesOrderItem::getDispatchedQty).sum();
            return new SalesOrderSummaryDto(
                    o.getId(),
                    o.getOrderNo(),
                    o.getOrderDate(),
                    o.getCustomer().getId(),
                    o.getCustomer().getName(),
                    o.getOrderMode(),
                    ordered,
                    dispatched,
                    o.getSubtotal(),
                    o.getDiscountAmount(),
                    o.getFreightAmount(),
                    o.getGrandTotal(),
                    o.getStatus(),
                    o.getCreatedAt(),
                    o.getCreatedBy());
        }
    }

    public record SalesOrderDetailDto(
            SalesOrderSummaryDto order,
            String notes,
            List<SalesOrderItemDto> items,
            List<DispatchDto> dispatches) {}
}
