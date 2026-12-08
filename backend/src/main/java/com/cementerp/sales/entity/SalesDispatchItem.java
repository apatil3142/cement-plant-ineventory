package com.cementerp.sales.entity;

import com.cementerp.catalog.entity.Product;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "sales_dispatch_items")
public class SalesDispatchItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dispatch_id", nullable = false)
    private SalesDispatch dispatch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sales_order_item_id", nullable = false)
    private SalesOrderItem salesOrderItem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "dispatched_qty", nullable = false)
    private int dispatchedQty;

    @Column(name = "unit_cogs_snapshot", nullable = false, precision = 14, scale = 4)
    private BigDecimal unitCogsSnapshot = BigDecimal.ZERO;

    public Long getId() { return id; }
    public SalesDispatch getDispatch() { return dispatch; }
    public void setDispatch(SalesDispatch dispatch) { this.dispatch = dispatch; }
    public SalesOrderItem getSalesOrderItem() { return salesOrderItem; }
    public void setSalesOrderItem(SalesOrderItem salesOrderItem) { this.salesOrderItem = salesOrderItem; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public int getDispatchedQty() { return dispatchedQty; }
    public void setDispatchedQty(int dispatchedQty) { this.dispatchedQty = dispatchedQty; }
    public BigDecimal getUnitCogsSnapshot() { return unitCogsSnapshot; }
    public void setUnitCogsSnapshot(BigDecimal unitCogsSnapshot) { this.unitCogsSnapshot = unitCogsSnapshot; }
}
