package com.cementerp.inventory.dto;

import com.cementerp.inventory.entity.FinishedGoodsAdjustment;
import com.cementerp.inventory.entity.InventoryTransaction;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class InventoryDtos {
    private InventoryDtos() {}

    public record FgStockItemDto(
            Long productId,
            String sku,
            String productName,
            Long categoryId,
            String categoryName,
            String unit,
            int curingDays,
            int curingQty,
            int availableQty,
            int reservedQty,
            int damagedQty,
            int totalGoodQty,
            BigDecimal avgUnitCost,
            BigDecimal stockValue,
            BigDecimal sellingPrice,
            Instant lastUpdatedAt) {}

    public record FgStockOverviewDto(
            Long plantId,
            String plantCode,
            int totalAvailableQty,
            int totalCuringQty,
            int totalReservedQty,
            int totalDamagedQty,
            BigDecimal totalValuation,
            List<FgStockItemDto> items) {}

    public record CuringReleaseRequest(
            Long plantId,
            @NotNull Long productId,
            @NotNull @Min(1) Integer quantity,
            @Size(max = 300) String remarks) {}

    public record FgLedgerEntryDto(
            Long id,
            Long productId,
            String productSku,
            String productName,
            String unit,
            InventoryTransaction.TxnType txnType,
            int qtyChange,
            int balanceAfter,
            BigDecimal unitCost,
            String refType,
            Long refId,
            String remarks,
            Instant createdAt,
            String createdBy) {

        public static FgLedgerEntryDto from(InventoryTransaction t) {
            return new FgLedgerEntryDto(
                    t.getId(),
                    t.getProduct().getId(),
                    t.getProduct().getSku(),
                    t.getProduct().getName(),
                    t.getProduct().getUnit(),
                    t.getTxnType(),
                    t.getQtyChange(),
                    t.getBalanceAfter(),
                    t.getUnitCost(),
                    t.getRefType(),
                    t.getRefId(),
                    t.getRemarks(),
                    t.getCreatedAt(),
                    t.getCreatedBy());
        }
    }

    public record CreateFgAdjustmentRequest(
            Long plantId,
            @NotNull Long productId,
            @NotNull FinishedGoodsAdjustment.AdjustmentType adjustmentType,
            @NotNull @Min(1) Integer quantity,
            @DecimalMin("0.0000") BigDecimal unitCost,
            @NotBlank @Size(max = 300) String reason) {}

    public record RejectFgAdjustmentRequest(@NotBlank @Size(max = 300) String rejectionReason) {}

    public record FgAdjustmentDto(
            Long id,
            Long productId,
            String productSku,
            String productName,
            String unit,
            FinishedGoodsAdjustment.AdjustmentType adjustmentType,
            int quantity,
            BigDecimal unitCost,
            String reason,
            FinishedGoodsAdjustment.Status status,
            String approvedBy,
            Instant approvedAt,
            String rejectionReason,
            Instant createdAt,
            String createdBy) {

        public static FgAdjustmentDto from(FinishedGoodsAdjustment a) {
            return new FgAdjustmentDto(
                    a.getId(),
                    a.getProduct().getId(),
                    a.getProduct().getSku(),
                    a.getProduct().getName(),
                    a.getProduct().getUnit(),
                    a.getAdjustmentType(),
                    a.getQuantity(),
                    a.getUnitCost(),
                    a.getReason(),
                    a.getStatus(),
                    a.getApprovedBy(),
                    a.getApprovedAt(),
                    a.getRejectionReason(),
                    a.getCreatedAt(),
                    a.getCreatedBy());
        }
    }
}
