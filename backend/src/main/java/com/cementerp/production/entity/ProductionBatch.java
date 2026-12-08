package com.cementerp.production.entity;

import com.cementerp.common.audit.BaseAuditableEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "production_batches")
public class ProductionBatch extends BaseAuditableEntity {

    public enum ApprovalStatus {
        IN_PROGRESS, PENDING_APPROVAL, APPROVED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "production_order_id", nullable = false)
    private ProductionOrder productionOrder;

    @Column(name = "batch_no", nullable = false, unique = true, length = 50)
    private String batchNo;

    @Column(name = "good_qty", nullable = false)
    private int goodQty = 0;

    @Column(name = "defective_qty", nullable = false)
    private int defectiveQty = 0;

    @Column(name = "wastage_qty", nullable = false)
    private int wastageQty = 0;

    @Column(name = "material_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal materialCost = BigDecimal.ZERO;

    @Column(name = "overhead_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal overheadCost = BigDecimal.ZERO;

    @Column(name = "unit_cost", nullable = false, precision = 14, scale = 4)
    private BigDecimal unitCost = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "approval_status", nullable = false, length = 30)
    private ApprovalStatus approvalStatus = ApprovalStatus.IN_PROGRESS;

    @Column(name = "approved_by", length = 100)
    private String approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "rejection_reason", length = 300)
    private String rejectionReason;

    @Column(name = "curing_ready_date")
    private LocalDate curingReadyDate;

    @Version
    private Long version;

    public int getTotalMoldedQty() {
        return goodQty + defectiveQty + wastageQty;
    }

    public Long getId() { return id; }
    public ProductionOrder getProductionOrder() { return productionOrder; }
    public void setProductionOrder(ProductionOrder productionOrder) { this.productionOrder = productionOrder; }
    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }
    public int getGoodQty() { return goodQty; }
    public void setGoodQty(int goodQty) { this.goodQty = goodQty; }
    public int getDefectiveQty() { return defectiveQty; }
    public void setDefectiveQty(int defectiveQty) { this.defectiveQty = defectiveQty; }
    public int getWastageQty() { return wastageQty; }
    public void setWastageQty(int wastageQty) { this.wastageQty = wastageQty; }
    public BigDecimal getMaterialCost() { return materialCost; }
    public void setMaterialCost(BigDecimal materialCost) { this.materialCost = materialCost; }
    public BigDecimal getOverheadCost() { return overheadCost; }
    public void setOverheadCost(BigDecimal overheadCost) { this.overheadCost = overheadCost; }
    public BigDecimal getUnitCost() { return unitCost; }
    public void setUnitCost(BigDecimal unitCost) { this.unitCost = unitCost; }
    public ApprovalStatus getApprovalStatus() { return approvalStatus; }
    public void setApprovalStatus(ApprovalStatus approvalStatus) { this.approvalStatus = approvalStatus; }
    public String getApprovedBy() { return approvedBy; }
    public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }
    public Instant getApprovedAt() { return approvedAt; }
    public void setApprovedAt(Instant approvedAt) { this.approvedAt = approvedAt; }
    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }
    public LocalDate getCuringReadyDate() { return curingReadyDate; }
    public void setCuringReadyDate(LocalDate curingReadyDate) { this.curingReadyDate = curingReadyDate; }
    public Long getVersion() { return version; }
}
