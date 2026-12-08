package com.cementerp.production.dto;

import com.cementerp.production.entity.MaterialConsumption;
import com.cementerp.production.entity.ProductionBatch;
import com.cementerp.production.entity.ProductionOrder;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class ProductionDtos {
    private ProductionDtos() {}

    public record CreateOrderRequest(
            Long plantId,
            @NotNull Long productId,
            @NotNull Long moldId,
            @NotNull @Min(1) Integer plannedQty,
            @NotNull LocalDate productionDate,
            @NotNull ProductionOrder.Shift shift,
            @Size(max = 500) String notes) {}

    public record ConsumptionItemRequest(
            @NotNull Long rawMaterialId,
            @DecimalMin("0.0000") BigDecimal plannedQty,
            @NotNull @DecimalMin("0.0001") BigDecimal actualQty) {}

    public record RecordConsumptionRequest(
            @NotEmpty @Valid List<ConsumptionItemRequest> items) {}

    public record SubmitOutputRequest(
            @NotNull @Min(0) Integer goodQty,
            @NotNull @Min(0) Integer defectiveQty,
            @NotNull @Min(0) Integer wastageQty,
            @DecimalMin("0.00") BigDecimal overheadCost) {}

    public record RejectBatchRequest(@NotBlank @Size(max = 300) String reason) {}

    public record BomRequirementDto(
            Long rawMaterialId,
            String rawMaterialCode,
            String rawMaterialName,
            String baseUnit,
            BigDecimal qtyPerUnit,
            BigDecimal plannedQty) {}

    public record MaterialConsumptionDto(
            Long id,
            Long rawMaterialId,
            String rawMaterialCode,
            String rawMaterialName,
            String baseUnit,
            BigDecimal plannedQty,
            BigDecimal actualQty,
            BigDecimal varianceQty,
            BigDecimal variancePercent,
            BigDecimal unitCostSnapshot,
            BigDecimal totalCost,
            Instant createdAt) {

        public static MaterialConsumptionDto from(MaterialConsumption c) {
            BigDecimal variance = c.getActualQty().subtract(c.getPlannedQty()).setScale(4, RoundingMode.HALF_UP);
            BigDecimal variancePct = c.getPlannedQty().compareTo(BigDecimal.ZERO) > 0
                    ? variance.multiply(BigDecimal.valueOf(100))
                            .divide(c.getPlannedQty(), 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            return new MaterialConsumptionDto(
                    c.getId(),
                    c.getRawMaterial().getId(),
                    c.getRawMaterial().getCode(),
                    c.getRawMaterial().getName(),
                    c.getRawMaterial().getBaseUnit(),
                    c.getPlannedQty(),
                    c.getActualQty(),
                    variance,
                    variancePct,
                    c.getUnitCostSnapshot(),
                    c.getTotalCost(),
                    c.getCreatedAt());
        }
    }

    public record OrderSummaryDto(
            Long id,
            String orderNo,
            String batchNo,
            Long productId,
            String productSku,
            String productName,
            int productCuringDays,
            Long moldId,
            String moldCode,
            int plannedQty,
            int goodQty,
            int defectiveQty,
            int wastageQty,
            BigDecimal efficiencyPercent,
            BigDecimal wastagePercent,
            BigDecimal materialCost,
            BigDecimal overheadCost,
            BigDecimal unitCost,
            LocalDate productionDate,
            ProductionOrder.Shift shift,
            ProductionOrder.Status status,
            LocalDate curingReadyDate,
            String approvedBy,
            String rejectionReason,
            Instant createdAt) {

        public static OrderSummaryDto from(ProductionOrder o, ProductionBatch b) {
            int good = b != null ? b.getGoodQty() : 0;
            int def = b != null ? b.getDefectiveQty() : 0;
            int waste = b != null ? b.getWastageQty() : 0;
            int total = good + def + waste;
            BigDecimal eff = total > 0
                    ? BigDecimal.valueOf(good * 100.0 / total).setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            BigDecimal wastePct = total > 0
                    ? BigDecimal.valueOf((def + waste) * 100.0 / total).setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;

            return new OrderSummaryDto(
                    o.getId(),
                    o.getOrderNo(),
                    b != null ? b.getBatchNo() : null,
                    o.getProduct().getId(),
                    o.getProduct().getSku(),
                    o.getProduct().getName(),
                    o.getProduct().getCuringDays(),
                    o.getMold().getId(),
                    o.getMold().getMoldCode(),
                    o.getPlannedQty(),
                    good,
                    def,
                    waste,
                    eff,
                    wastePct,
                    b != null ? b.getMaterialCost() : BigDecimal.ZERO,
                    b != null ? b.getOverheadCost() : BigDecimal.ZERO,
                    b != null ? b.getUnitCost() : BigDecimal.ZERO,
                    o.getProductionDate(),
                    o.getShift(),
                    o.getStatus(),
                    b != null ? b.getCuringReadyDate() : null,
                    b != null ? b.getApprovedBy() : null,
                    b != null ? b.getRejectionReason() : null,
                    o.getCreatedAt());
        }
    }

    public record OrderDetailDto(
            OrderSummaryDto order,
            String notes,
            List<BomRequirementDto> bomRequirements,
            List<MaterialConsumptionDto> consumptions) {}
}
