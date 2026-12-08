package com.cementerp.mold.entity;

import com.cementerp.catalog.entity.Product;
import com.cementerp.common.audit.BaseAuditableEntity;
import com.cementerp.common.plant.Plant;
import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "molds")
public class Mold extends BaseAuditableEntity {

    public enum Status {
        AVAILABLE, IN_USE, MAINTENANCE, RETIRED
    }

    public enum Condition {
        GOOD, FAIR, NEEDS_REPAIR, WORN_OUT
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plant_id", nullable = false)
    private Plant plant;

    @Column(name = "mold_code", nullable = false, unique = true, length = 50)
    private String moldCode;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 80)
    private String category;

    @Column(name = "cavity_capacity", nullable = false)
    private int cavityCapacity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Status status = Status.AVAILABLE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Condition condition = Condition.GOOD;

    @Column(name = "total_cycles_used", nullable = false)
    private int totalCyclesUsed = 0;

    @Column(name = "maintenance_cycle_limit", nullable = false)
    private int maintenanceCycleLimit = 50000;

    @Column(nullable = false)
    private boolean active = true;

    @Version
    private Long version;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "mold_product_compatibility",
            joinColumns = @JoinColumn(name = "mold_id"),
            inverseJoinColumns = @JoinColumn(name = "product_id"))
    private Set<Product> compatibleProducts = new HashSet<>();

    public Long getId() { return id; }
    public Plant getPlant() { return plant; }
    public void setPlant(Plant plant) { this.plant = plant; }
    public String getMoldCode() { return moldCode; }
    public void setMoldCode(String moldCode) { this.moldCode = moldCode; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public int getCavityCapacity() { return cavityCapacity; }
    public void setCavityCapacity(int cavityCapacity) { this.cavityCapacity = cavityCapacity; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public Condition getCondition() { return condition; }
    public void setCondition(Condition condition) { this.condition = condition; }
    public int getTotalCyclesUsed() { return totalCyclesUsed; }
    public void setTotalCyclesUsed(int totalCyclesUsed) { this.totalCyclesUsed = totalCyclesUsed; }
    public int getMaintenanceCycleLimit() { return maintenanceCycleLimit; }
    public void setMaintenanceCycleLimit(int maintenanceCycleLimit) { this.maintenanceCycleLimit = maintenanceCycleLimit; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Long getVersion() { return version; }
    public Set<Product> getCompatibleProducts() { return compatibleProducts; }
    public void setCompatibleProducts(Set<Product> compatibleProducts) { this.compatibleProducts = compatibleProducts; }
}
