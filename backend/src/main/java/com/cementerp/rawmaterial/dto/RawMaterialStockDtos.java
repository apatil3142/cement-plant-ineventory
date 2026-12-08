package com.cementerp.rawmaterial.dto;

import com.cementerp.rawmaterial.entity.RawMaterialAdjustment;
import com.cementerp.rawmaterial.entity.RawMaterialPurchase;
import com.cementerp.rawmaterial.entity.RawMaterialPurchaseItem;
import com.cementerp.rawmaterial.entity.RawMaterialTransaction;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class RawMaterialStockDtos {
    private RawMaterialStockDtos() {}

    public record StockSummaryDto(
            Long rawMaterialId,
            String code,
            String name,
            String baseUnit,
            BigDecimal currentQty,
            BigDecimal weightedAvgCost,
            BigDecimal stockValue,
            BigDecimal minStockLevel,
            boolean lowStock,
            Instant lastUpdatedAt) {}

    public record StockOverviewDto(
            Long plantId,
            String plantCode,
            int totalMaterials,
            int lowStockCount,
            BigDecimal totalValuation,
            List<StockSummaryDto> items) {}

    public record LedgerEntryDto(
            Long id,
            Long rawMaterialId,
            String rawMaterialCode,
            String rawMaterialName,
            String baseUnit,
            RawMaterialTransaction.TxnType txnType,
            BigDecimal qtyChange,
            BigDecimal balanceAfter,
            BigDecimal unitCost,
            String refType,
            Long refId,
            String remarks,
            Instant createdAt,
            String createdBy) {

        public static LedgerEntryDto from(RawMaterialTransaction t) {
            return new LedgerEntryDto(
                    t.getId(),
                    t.getRawMaterial().getId(),
                    t.getRawMaterial().getCode(),
                    t.getRawMaterial().getName(),
                    t.getRawMaterial().getBaseUnit(),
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

    public record CreatePurchaseItemRequest(
            @NotNull Long rawMaterialId,
            @NotBlank @Size(max = 30) String purchaseUnit,
            @NotNull @DecimalMin("0.0001") BigDecimal purchaseQty,
            @DecimalMin("0.0001") BigDecimal conversionFactor,
            @NotNull @DecimalMin("0.0000") BigDecimal unitPrice) {}

    public record CreatePurchaseRequest(
            Long plantId,
            @NotNull Long supplierId,
            @Size(max = 80) String invoiceNo,
            @NotNull LocalDate purchaseDate,
            @DecimalMin("0.00") BigDecimal taxAmount,
            @Size(max = 500) String notes,
            @NotEmpty @Valid List<CreatePurchaseItemRequest> items) {}

    public record PurchaseItemDto(
            Long id,
            Long rawMaterialId,
            String rawMaterialCode,
            String rawMaterialName,
            String baseUnit,
            String purchaseUnit,
            BigDecimal purchaseQty,
            BigDecimal conversionFactor,
            BigDecimal baseQty,
            BigDecimal unitPrice,
            BigDecimal baseUnitCost,
            BigDecimal lineTotal) {

        public static PurchaseItemDto from(RawMaterialPurchaseItem item) {
            return new PurchaseItemDto(
                    item.getId(),
                    item.getRawMaterial().getId(),
                    item.getRawMaterial().getCode(),
                    item.getRawMaterial().getName(),
                    item.getRawMaterial().getBaseUnit(),
                    item.getPurchaseUnit(),
                    item.getPurchaseQty(),
                    item.getConversionFactor(),
                    item.getBaseQty(),
                    item.getUnitPrice(),
                    item.getBaseUnitCost(),
                    item.getLineTotal());
        }
    }

    public record PurchaseSummaryDto(
            Long id,
            String purchaseNo,
            String invoiceNo,
            LocalDate purchaseDate,
            Long supplierId,
            String supplierName,
            BigDecimal subtotal,
            BigDecimal taxAmount,
            BigDecimal totalAmount,
            RawMaterialPurchase.PaymentStatus paymentStatus,
            String notes,
            Instant createdAt,
            String createdBy) {

        public static PurchaseSummaryDto from(RawMaterialPurchase p) {
            return new PurchaseSummaryDto(
                    p.getId(),
                    p.getPurchaseNo(),
                    p.getInvoiceNo(),
                    p.getPurchaseDate(),
                    p.getSupplier().getId(),
                    p.getSupplier().getName(),
                    p.getSubtotal(),
                    p.getTaxAmount(),
                    p.getTotalAmount(),
                    p.getPaymentStatus(),
                    p.getNotes(),
                    p.getCreatedAt(),
                    p.getCreatedBy());
        }
    }

    public record PurchaseDetailDto(
            Long id,
            String purchaseNo,
            String invoiceNo,
            LocalDate purchaseDate,
            Long supplierId,
            String supplierName,
            BigDecimal subtotal,
            BigDecimal taxAmount,
            BigDecimal totalAmount,
            RawMaterialPurchase.PaymentStatus paymentStatus,
            String notes,
            Instant createdAt,
            String createdBy,
            List<PurchaseItemDto> items) {

        public static PurchaseDetailDto from(RawMaterialPurchase p) {
            return new PurchaseDetailDto(
                    p.getId(),
                    p.getPurchaseNo(),
                    p.getInvoiceNo(),
                    p.getPurchaseDate(),
                    p.getSupplier().getId(),
                    p.getSupplier().getName(),
                    p.getSubtotal(),
                    p.getTaxAmount(),
                    p.getTotalAmount(),
                    p.getPaymentStatus(),
                    p.getNotes(),
                    p.getCreatedAt(),
                    p.getCreatedBy(),
                    p.getItems().stream().map(PurchaseItemDto::from).toList());
        }
    }

    public record CreateAdjustmentRequest(
            Long plantId,
            @NotNull Long rawMaterialId,
            @NotNull RawMaterialAdjustment.AdjustmentType adjustmentType,
            @NotNull @DecimalMin("0.0001") BigDecimal quantity,
            @DecimalMin("0.0000") BigDecimal unitCost,
            @NotBlank @Size(max = 300) String reason) {}

    public record RejectAdjustmentRequest(@NotBlank @Size(max = 300) String rejectionReason) {}

    public record AdjustmentDto(
            Long id,
            Long rawMaterialId,
            String rawMaterialCode,
            String rawMaterialName,
            String baseUnit,
            RawMaterialAdjustment.AdjustmentType adjustmentType,
            BigDecimal quantity,
            BigDecimal unitCost,
            String reason,
            RawMaterialAdjustment.Status status,
            String approvedBy,
            Instant approvedAt,
            String rejectionReason,
            Instant createdAt,
            String createdBy) {

        public static AdjustmentDto from(RawMaterialAdjustment a) {
            return new AdjustmentDto(
                    a.getId(),
                    a.getRawMaterial().getId(),
                    a.getRawMaterial().getCode(),
                    a.getRawMaterial().getName(),
                    a.getRawMaterial().getBaseUnit(),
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
