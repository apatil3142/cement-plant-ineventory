-- ============================================================================
-- V3: Phase 2 Raw Material Stock, Purchases, MWAC, Immutable Ledger & Adjustments
-- ============================================================================

CREATE TABLE raw_material_stocks (
    id                BIGSERIAL PRIMARY KEY,
    plant_id          BIGINT         NOT NULL REFERENCES plants(id),
    raw_material_id   BIGINT         NOT NULL REFERENCES raw_materials(id),
    current_qty       NUMERIC(14, 4) NOT NULL DEFAULT 0.0000 CHECK (current_qty >= 0),
    weighted_avg_cost NUMERIC(14, 4) NOT NULL DEFAULT 0.0000 CHECK (weighted_avg_cost >= 0),
    version           BIGINT         NOT NULL DEFAULT 0,
    created_at        TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by        VARCHAR(100)   NOT NULL DEFAULT 'system',
    updated_by        VARCHAR(100)   NOT NULL DEFAULT 'system',
    CONSTRAINT uk_rm_stock_plant_material UNIQUE (plant_id, raw_material_id)
);

CREATE INDEX idx_rm_stock_plant_id ON raw_material_stocks(plant_id);

CREATE TABLE raw_material_purchases (
    id             BIGSERIAL PRIMARY KEY,
    plant_id       BIGINT         NOT NULL REFERENCES plants(id),
    supplier_id    BIGINT         NOT NULL REFERENCES suppliers(id),
    purchase_no    VARCHAR(50)    NOT NULL UNIQUE,
    invoice_no     VARCHAR(80),
    purchase_date  DATE           NOT NULL,
    subtotal       NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (subtotal >= 0),
    tax_amount     NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (tax_amount >= 0),
    total_amount   NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (total_amount >= 0),
    payment_status VARCHAR(30)    NOT NULL DEFAULT 'UNPAID',
    notes          VARCHAR(500),
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by     VARCHAR(100)   NOT NULL DEFAULT 'system',
    updated_by     VARCHAR(100)   NOT NULL DEFAULT 'system'
);

CREATE INDEX idx_rm_purchases_plant_date ON raw_material_purchases(plant_id, purchase_date DESC);
CREATE INDEX idx_rm_purchases_supplier_id ON raw_material_purchases(supplier_id);

CREATE TABLE raw_material_purchase_items (
    id                BIGSERIAL PRIMARY KEY,
    purchase_id       BIGINT         NOT NULL REFERENCES raw_material_purchases(id) ON DELETE CASCADE,
    raw_material_id   BIGINT         NOT NULL REFERENCES raw_materials(id),
    purchase_unit     VARCHAR(30)    NOT NULL,
    purchase_qty      NUMERIC(14, 4) NOT NULL CHECK (purchase_qty > 0),
    conversion_factor NUMERIC(14, 4) NOT NULL CHECK (conversion_factor > 0),
    base_qty          NUMERIC(14, 4) NOT NULL CHECK (base_qty > 0),
    unit_price        NUMERIC(14, 4) NOT NULL CHECK (unit_price >= 0),
    base_unit_cost    NUMERIC(14, 4) NOT NULL CHECK (base_unit_cost >= 0),
    line_total        NUMERIC(14, 2) NOT NULL CHECK (line_total >= 0)
);

CREATE INDEX idx_rm_purchase_items_purchase_id ON raw_material_purchase_items(purchase_id);

CREATE TABLE raw_material_transactions (
    id              BIGSERIAL PRIMARY KEY,
    plant_id        BIGINT         NOT NULL REFERENCES plants(id),
    raw_material_id BIGINT         NOT NULL REFERENCES raw_materials(id),
    txn_type        VARCHAR(30)    NOT NULL,
    qty_change      NUMERIC(14, 4) NOT NULL,
    balance_after   NUMERIC(14, 4) NOT NULL CHECK (balance_after >= 0),
    unit_cost       NUMERIC(14, 4) NOT NULL CHECK (unit_cost >= 0),
    ref_type        VARCHAR(40)    NOT NULL,
    ref_id          BIGINT,
    remarks         VARCHAR(500),
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by      VARCHAR(100)   NOT NULL DEFAULT 'system'
);

CREATE INDEX idx_rm_txn_plant_material_created
    ON raw_material_transactions(plant_id, raw_material_id, created_at DESC);

CREATE TABLE raw_material_adjustments (
    id               BIGSERIAL PRIMARY KEY,
    plant_id         BIGINT         NOT NULL REFERENCES plants(id),
    raw_material_id  BIGINT         NOT NULL REFERENCES raw_materials(id),
    adjustment_type  VARCHAR(30)    NOT NULL,
    quantity         NUMERIC(14, 4) NOT NULL CHECK (quantity > 0),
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

CREATE INDEX idx_rm_adjustments_plant_status ON raw_material_adjustments(plant_id, status, created_at DESC);
