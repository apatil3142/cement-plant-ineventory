package com.cementerp.production.entity;

import com.cementerp.catalog.entity.Product;
import com.cementerp.common.audit.BaseAuditableEntity;
import com.cementerp.common.plant.Plant;
import com.cementerp.mold.entity.Mold;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "production_orders")
public class ProductionOrder extends BaseAuditableEntity {

    public enum Shift {
        MORNING, EVENING, NIGHT, GENERAL
    }

    public enum Status {
        IN_PROGRESS, PENDING_APPROVAL, APPROVED, CANCELLED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plant_id", nullable = false)
    private Plant plant;

    @Column(name = "order_no", nullable = false, unique = true, length = 50)
    private String orderNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mold_id", nullable = false)
    private Mold mold;

    @Column(name = "planned_qty", nullable = false)
    private int plannedQty;

    @Column(name = "production_date", nullable = false)
    private LocalDate productionDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Shift shift = Shift.GENERAL;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Status status = Status.IN_PROGRESS;

    @Column(length = 500)
    private String notes;

    public Long getId() { return id; }
    public Plant getPlant() { return plant; }
    public void setPlant(Plant plant) { this.plant = plant; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public Mold getMold() { return mold; }
    public void setMold(Mold mold) { this.mold = mold; }
    public int getPlannedQty() { return plannedQty; }
    public void setPlannedQty(int plannedQty) { this.plannedQty = plannedQty; }
    public LocalDate getProductionDate() { return productionDate; }
    public void setProductionDate(LocalDate productionDate) { this.productionDate = productionDate; }
    public Shift getShift() { return shift; }
    public void setShift(Shift shift) { this.shift = shift; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
