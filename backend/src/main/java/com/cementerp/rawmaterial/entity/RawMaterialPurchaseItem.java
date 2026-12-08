package com.cementerp.rawmaterial.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "raw_material_purchase_items")
public class RawMaterialPurchaseItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_id", nullable = false)
    private RawMaterialPurchase purchase;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "raw_material_id", nullable = false)
    private RawMaterial rawMaterial;

    @Column(name = "purchase_unit", nullable = false, length = 30)
    private String purchaseUnit;

    @Column(name = "purchase_qty", nullable = false, precision = 14, scale = 4)
    private BigDecimal purchaseQty;

    @Column(name = "conversion_factor", nullable = false, precision = 14, scale = 4)
    private BigDecimal conversionFactor;

    @Column(name = "base_qty", nullable = false, precision = 14, scale = 4)
    private BigDecimal baseQty;

    @Column(name = "unit_price", nullable = false, precision = 14, scale = 4)
    private BigDecimal unitPrice;

    @Column(name = "base_unit_cost", nullable = false, precision = 14, scale = 4)
    private BigDecimal baseUnitCost;

    @Column(name = "line_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal lineTotal;

    public Long getId() { return id; }
    public RawMaterialPurchase getPurchase() { return purchase; }
    public void setPurchase(RawMaterialPurchase purchase) { this.purchase = purchase; }
    public RawMaterial getRawMaterial() { return rawMaterial; }
    public void setRawMaterial(RawMaterial rawMaterial) { this.rawMaterial = rawMaterial; }
    public String getPurchaseUnit() { return purchaseUnit; }
    public void setPurchaseUnit(String purchaseUnit) { this.purchaseUnit = purchaseUnit; }
    public BigDecimal getPurchaseQty() { return purchaseQty; }
    public void setPurchaseQty(BigDecimal purchaseQty) { this.purchaseQty = purchaseQty; }
    public BigDecimal getConversionFactor() { return conversionFactor; }
    public void setConversionFactor(BigDecimal conversionFactor) { this.conversionFactor = conversionFactor; }
    public BigDecimal getBaseQty() { return baseQty; }
    public void setBaseQty(BigDecimal baseQty) { this.baseQty = baseQty; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public BigDecimal getBaseUnitCost() { return baseUnitCost; }
    public void setBaseUnitCost(BigDecimal baseUnitCost) { this.baseUnitCost = baseUnitCost; }
    public BigDecimal getLineTotal() { return lineTotal; }
    public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }
}
