package com.cementerp.inventory.entity;

import com.cementerp.catalog.entity.Product;
import com.cementerp.common.audit.BaseAuditableEntity;
import com.cementerp.common.plant.Plant;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(
        name = "finished_goods_stocks",
        uniqueConstraints = @UniqueConstraint(name = "uk_fg_stock_plant_product", columnNames = {"plant_id", "product_id"}))
public class FinishedGoodsStock extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plant_id", nullable = false)
    private Plant plant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "curing_qty", nullable = false)
    private int curingQty = 0;

    @Column(name = "available_qty", nullable = false)
    private int availableQty = 0;

    @Column(name = "reserved_qty", nullable = false)
    private int reservedQty = 0;

    @Column(name = "damaged_qty", nullable = false)
    private int damagedQty = 0;

    @Column(name = "avg_unit_cost", nullable = false, precision = 14, scale = 4)
    private BigDecimal avgUnitCost = BigDecimal.ZERO;

    @Version
    private Long version;

    public int getTotalGoodQty() {
        return curingQty + availableQty + reservedQty;
    }

    public Long getId() { return id; }
    public Plant getPlant() { return plant; }
    public void setPlant(Plant plant) { this.plant = plant; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public int getCuringQty() { return curingQty; }
    public void setCuringQty(int curingQty) { this.curingQty = curingQty; }
    public int getAvailableQty() { return availableQty; }
    public void setAvailableQty(int availableQty) { this.availableQty = availableQty; }
    public int getReservedQty() { return reservedQty; }
    public void setReservedQty(int reservedQty) { this.reservedQty = reservedQty; }
    public int getDamagedQty() { return damagedQty; }
    public void setDamagedQty(int damagedQty) { this.damagedQty = damagedQty; }
    public BigDecimal getAvgUnitCost() { return avgUnitCost; }
    public void setAvgUnitCost(BigDecimal avgUnitCost) { this.avgUnitCost = avgUnitCost; }
    public Long getVersion() { return version; }
}
