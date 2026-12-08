-- ============================================================================
-- V5: Phase 4 Finished Goods Adjustments, Dual-Mode Sales Orders & Dispatches
-- ============================================================================

CREATE TABLE finished_goods_adjustments (
    id               BIGSERIAL PRIMARY KEY,
    plant_id         BIGINT         NOT NULL REFERENCES plants(id),
    product_id       BIGINT         NOT NULL REFERENCES products(id),
    adjustment_type  VARCHAR(30)    NOT NULL,
    quantity         INT            NOT NULL CHECK (quantity > 0),
    unit_cost        NUMERIC(14, 4) CHECK (unit_cost IS NULL OR unit_cost >= 0),
    reason           VARCHAR(300)   NOT NULL,
    status           VARCHAR(30)    NOT NULL DEFAULT 'PENDING',
    approved_by      VARCHAR(100),
    approved_at      TIMESTAMPTZ,
    rejection_reason VARCHAR(300),
    created_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by       VARCHAR(100)   NOT NULL DEFAULT 'system',
    updated_by       VARCHAR(100)   NOT NULL DEFAULT 'system'
);

CREATE INDEX idx_fg_adjustments_plant_status ON finished_goods_adjustments(plant_id, status, created_at DESC);

CREATE TABLE sales_orders (
    id              BIGSERIAL PRIMARY KEY,
    plant_id        BIGINT         NOT NULL REFERENCES plants(id),
    order_no        VARCHAR(50)    NOT NULL UNIQUE,
    customer_id     BIGINT         NOT NULL REFERENCES customers(id),
    order_date      DATE           NOT NULL,
    order_mode      VARCHAR(30)    NOT NULL DEFAULT 'RESERVE_DISPATCH',
    subtotal        NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (subtotal >= 0),
    discount_amount NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (discount_amount >= 0),
    tax_amount      NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (tax_amount >= 0),
    freight_amount  NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (freight_amount >= 0),
    grand_total     NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (grand_total >= 0),
    status          VARCHAR(30)    NOT NULL DEFAULT 'CONFIRMED',
    notes           VARCHAR(500),
    version         BIGINT         NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by      VARCHAR(100)   NOT NULL DEFAULT 'system',
    updated_by      VARCHAR(100)   NOT NULL DEFAULT 'system'
);

CREATE INDEX idx_sales_orders_plant_date ON sales_orders(plant_id, order_date DESC, status);
CREATE INDEX idx_sales_orders_customer_id ON sales_orders(customer_id);

CREATE TABLE sales_order_items (
    id                 BIGSERIAL PRIMARY KEY,
    sales_order_id     BIGINT         NOT NULL REFERENCES sales_orders(id) ON DELETE CASCADE,
    product_id         BIGINT         NOT NULL REFERENCES products(id),
    ordered_qty        INT            NOT NULL CHECK (ordered_qty > 0),
    dispatched_qty     INT            NOT NULL DEFAULT 0 CHECK (dispatched_qty >= 0 AND dispatched_qty <= ordered_qty),
    unit_price         NUMERIC(14, 2) NOT NULL CHECK (unit_price >= 0),
    unit_cogs_snapshot NUMERIC(14, 4) NOT NULL DEFAULT 0.0000 CHECK (unit_cogs_snapshot >= 0),
    line_total         NUMERIC(14, 2) NOT NULL CHECK (line_total >= 0)
);

CREATE INDEX idx_sales_order_items_order_id ON sales_order_items(sales_order_id);

CREATE TABLE sales_dispatches (
    id             BIGSERIAL PRIMARY KEY,
    sales_order_id BIGINT       NOT NULL REFERENCES sales_orders(id) ON DELETE CASCADE,
    dispatch_no    VARCHAR(50)  NOT NULL UNIQUE,
    dispatch_date  DATE         NOT NULL,
    vehicle_no     VARCHAR(50),
    driver_name    VARCHAR(100),
    notes          VARCHAR(300),
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by     VARCHAR(100) NOT NULL DEFAULT 'system'
);

CREATE INDEX idx_sales_dispatches_order_id ON sales_dispatches(sales_order_id, created_at DESC);

CREATE TABLE sales_dispatch_items (
    id                 BIGSERIAL PRIMARY KEY,
    dispatch_id        BIGINT         NOT NULL REFERENCES sales_dispatches(id) ON DELETE CASCADE,
    sales_order_item_id BIGINT        NOT NULL REFERENCES sales_order_items(id),
    product_id         BIGINT         NOT NULL REFERENCES products(id),
    dispatched_qty     INT            NOT NULL CHECK (dispatched_qty > 0),
    unit_cogs_snapshot NUMERIC(14, 4) NOT NULL DEFAULT 0.0000 CHECK (unit_cogs_snapshot >= 0)
);

CREATE INDEX idx_sales_dispatch_items_dispatch_id ON sales_dispatch_items(dispatch_id);
