package com.cementerp.rawmaterial.entity;

import com.cementerp.common.audit.BaseAuditableEntity;
import com.cementerp.common.plant.Plant;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(
        name = "raw_material_stocks",
        uniqueConstraints = @UniqueConstraint(name = "uk_rm_stock_plant_material", columnNames = {"plant_id", "raw_material_id"}))
public class RawMaterialStock extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plant_id", nullable = false)
    private Plant plant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "raw_material_id", nullable = false)
    private RawMaterial rawMaterial;

    @Column(name = "current_qty", nullable = false, precision = 14, scale = 4)
    private BigDecimal currentQty = BigDecimal.ZERO;

    @Column(name = "weighted_avg_cost", nullable = false, precision = 14, scale = 4)
    private BigDecimal weightedAvgCost = BigDecimal.ZERO;

    @Version
    private Long version;

    public Long getId() { return id; }
    public Plant getPlant() { return plant; }
    public void setPlant(Plant plant) { this.plant = plant; }
    public RawMaterial getRawMaterial() { return rawMaterial; }
    public void setRawMaterial(RawMaterial rawMaterial) { this.rawMaterial = rawMaterial; }
    public BigDecimal getCurrentQty() { return currentQty; }
    public void setCurrentQty(BigDecimal currentQty) { this.currentQty = currentQty; }
    public BigDecimal getWeightedAvgCost() { return weightedAvgCost; }
    public void setWeightedAvgCost(BigDecimal weightedAvgCost) { this.weightedAvgCost = weightedAvgCost; }
    public Long getVersion() { return version; }
}
