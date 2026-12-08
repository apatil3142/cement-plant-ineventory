package com.cementerp.mold.entity;

import com.cementerp.common.audit.BaseAuditableEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "mold_maintenances")
public class MoldMaintenance extends BaseAuditableEntity {

    public enum MaintenanceType {
        PREVENTIVE, REPAIR, CALIBRATION, RELINING
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mold_id", nullable = false)
    private Mold mold;

    @Column(name = "service_date", nullable = false)
    private LocalDate serviceDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "maintenance_type", nullable = false, length = 50)
    private MaintenanceType maintenanceType;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal cost = BigDecimal.ZERO;

    @Column(name = "reset_cycle_counter", nullable = false)
    private boolean resetCycleCounter = false;

    @Column(length = 500)
    private String notes;

    public Long getId() { return id; }
    public Mold getMold() { return mold; }
    public void setMold(Mold mold) { this.mold = mold; }
    public LocalDate getServiceDate() { return serviceDate; }
    public void setServiceDate(LocalDate serviceDate) { this.serviceDate = serviceDate; }
    public MaintenanceType getMaintenanceType() { return maintenanceType; }
    public void setMaintenanceType(MaintenanceType maintenanceType) { this.maintenanceType = maintenanceType; }
    public BigDecimal getCost() { return cost; }
    public void setCost(BigDecimal cost) { this.cost = cost; }
    public boolean isResetCycleCounter() { return resetCycleCounter; }
    public void setResetCycleCounter(boolean resetCycleCounter) { this.resetCycleCounter = resetCycleCounter; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
