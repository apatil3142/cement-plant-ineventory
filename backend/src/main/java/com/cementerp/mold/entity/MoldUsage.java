package com.cementerp.mold.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "mold_usages")
public class MoldUsage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mold_id", nullable = false)
    private Mold mold;

    @Column(name = "production_batch_id", nullable = false)
    private Long productionBatchId;

    @Column(name = "cycles_run", nullable = false)
    private int cyclesRun;

    @Column(name = "used_date", nullable = false)
    private LocalDate usedDate;

    @Column(nullable = false, length = 30)
    private String shift;

    @Column(length = 300)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "created_by", nullable = false, updatable = false, length = 100)
    private String createdBy = "system";

    public Long getId() { return id; }
    public Mold getMold() { return mold; }
    public void setMold(Mold mold) { this.mold = mold; }
    public Long getProductionBatchId() { return productionBatchId; }
    public void setProductionBatchId(Long productionBatchId) { this.productionBatchId = productionBatchId; }
    public int getCyclesRun() { return cyclesRun; }
    public void setCyclesRun(int cyclesRun) { this.cyclesRun = cyclesRun; }
    public LocalDate getUsedDate() { return usedDate; }
    public void setUsedDate(LocalDate usedDate) { this.usedDate = usedDate; }
    public String getShift() { return shift; }
    public void setShift(String shift) { this.shift = shift; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getCreatedAt() { return createdAt; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
}
