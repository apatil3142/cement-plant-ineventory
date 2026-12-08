package com.cementerp.rawmaterial.entity;

import com.cementerp.common.audit.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "raw_materials")
public class RawMaterial extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "base_unit", nullable = false, length = 30)
    private String baseUnit;

    @Column(name = "default_purchase_unit", length = 30)
    private String defaultPurchaseUnit;

    @Column(name = "purchase_to_base_factor", nullable = false, precision = 14, scale = 4)
    private BigDecimal purchaseToBaseFactor = BigDecimal.ONE;

    @Column(name = "min_stock_level", nullable = false, precision = 14, scale = 4)
    private BigDecimal minStockLevel = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBaseUnit() {
        return baseUnit;
    }

    public void setBaseUnit(String baseUnit) {
        this.baseUnit = baseUnit;
    }

    public String getDefaultPurchaseUnit() {
        return defaultPurchaseUnit;
    }

    public void setDefaultPurchaseUnit(String defaultPurchaseUnit) {
        this.defaultPurchaseUnit = defaultPurchaseUnit;
    }

    public BigDecimal getPurchaseToBaseFactor() {
        return purchaseToBaseFactor;
    }

    public void setPurchaseToBaseFactor(BigDecimal purchaseToBaseFactor) {
        this.purchaseToBaseFactor = purchaseToBaseFactor;
    }

    public BigDecimal getMinStockLevel() {
        return minStockLevel;
    }

    public void setMinStockLevel(BigDecimal minStockLevel) {
        this.minStockLevel = minStockLevel;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
