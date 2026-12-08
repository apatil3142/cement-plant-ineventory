-- ============================================================================
-- V4: Phase 3 Production Orders, Batches, Consumption, Mold Usage/Maintenance
--     & Finished Goods Stock + Immutable FG Inventory Ledger
-- ============================================================================

CREATE TABLE finished_goods_stocks (
    id            BIGSERIAL PRIMARY KEY,
    plant_id      BIGINT         NOT NULL REFERENCES plants(id),
    product_id    BIGINT         NOT NULL REFERENCES products(id),
    curing_qty    INT            NOT NULL DEFAULT 0 CHECK (curing_qty >= 0),
    available_qty INT            NOT NULL DEFAULT 0 CHECK (available_qty >= 0),
    reserved_qty  INT            NOT NULL DEFAULT 0 CHECK (reserved_qty >= 0),
    damaged_qty   INT            NOT NULL DEFAULT 0 CHECK (damaged_qty >= 0),
    avg_unit_cost NUMERIC(14, 4) NOT NULL DEFAULT 0.0000 CHECK (avg_unit_cost >= 0),
    version       BIGINT         NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by    VARCHAR(100)   NOT NULL DEFAULT 'system',
    updated_by    VARCHAR(100)   NOT NULL DEFAULT 'system',
    CONSTRAINT uk_fg_stock_plant_product UNIQUE (plant_id, product_id)
);

CREATE INDEX idx_fg_stock_plant_id ON finished_goods_stocks(plant_id);

CREATE TABLE inventory_transactions (
    id            BIGSERIAL PRIMARY KEY,
    plant_id      BIGINT         NOT NULL REFERENCES plants(id),
    product_id    BIGINT         NOT NULL REFERENCES products(id),
    txn_type      VARCHAR(40)    NOT NULL,
    qty_change    INT            NOT NULL,
    balance_after INT            NOT NULL CHECK (balance_after >= 0),
    unit_cost     NUMERIC(14, 4) NOT NULL DEFAULT 0.0000 CHECK (unit_cost >= 0),
    ref_type      VARCHAR(40)    NOT NULL,
    ref_id        BIGINT,
    remarks       VARCHAR(500),
    created_at    TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by    VARCHAR(100)   NOT NULL DEFAULT 'system'
);

CREATE INDEX idx_inv_txn_plant_product_created
    ON inventory_transactions(plant_id, product_id, created_at DESC);

CREATE TABLE production_orders (
    id              BIGSERIAL PRIMARY KEY,
    plant_id        BIGINT       NOT NULL REFERENCES plants(id),
    order_no        VARCHAR(50)  NOT NULL UNIQUE,
    product_id      BIGINT       NOT NULL REFERENCES products(id),
    mold_id         BIGINT       NOT NULL REFERENCES molds(id),
    planned_qty     INT          NOT NULL CHECK (planned_qty > 0),
    production_date DATE         NOT NULL,
    shift           VARCHAR(30)  NOT NULL,
    status          VARCHAR(30)  NOT NULL DEFAULT 'IN_PROGRESS',
    notes           VARCHAR(500),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by      VARCHAR(100) NOT NULL DEFAULT 'system',
    updated_by      VARCHAR(100) NOT NULL DEFAULT 'system'
);

CREATE INDEX idx_prod_orders_plant_date_status ON production_orders(plant_id, production_date DESC, status);
CREATE INDEX idx_prod_orders_mold_date_shift ON production_orders(mold_id, production_date, shift);

CREATE TABLE production_batches (
    id                  BIGSERIAL PRIMARY KEY,
    production_order_id BIGINT         NOT NULL REFERENCES production_orders(id) ON DELETE CASCADE,
    batch_no            VARCHAR(50)    NOT NULL UNIQUE,
    good_qty            INT            NOT NULL DEFAULT 0 CHECK (good_qty >= 0),
    defective_qty       INT            NOT NULL DEFAULT 0 CHECK (defective_qty >= 0),
    wastage_qty         INT            NOT NULL DEFAULT 0 CHECK (wastage_qty >= 0),
    material_cost       NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (material_cost >= 0),
    overhead_cost       NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (overhead_cost >= 0),
    unit_cost           NUMERIC(14, 4) NOT NULL DEFAULT 0.0000 CHECK (unit_cost >= 0),
    approval_status     VARCHAR(30)    NOT NULL DEFAULT 'IN_PROGRESS',
    approved_by         VARCHAR(100),
    approved_at         TIMESTAMPTZ,
    rejection_reason    VARCHAR(300),
    curing_ready_date   DATE,
    version             BIGINT         NOT NULL DEFAULT 0,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by          VARCHAR(100)   NOT NULL DEFAULT 'system',
    updated_by          VARCHAR(100)   NOT NULL DEFAULT 'system'
);

CREATE INDEX idx_prod_batches_order_id ON production_batches(production_order_id);

CREATE TABLE material_consumptions (
    id                  BIGSERIAL PRIMARY KEY,
    production_batch_id BIGINT         NOT NULL REFERENCES production_batches(id) ON DELETE CASCADE,
    raw_material_id     BIGINT         NOT NULL REFERENCES raw_materials(id),
    planned_qty         NUMERIC(14, 4) NOT NULL DEFAULT 0.0000 CHECK (planned_qty >= 0),
    actual_qty          NUMERIC(14, 4) NOT NULL CHECK (actual_qty > 0),
    unit_cost_snapshot  NUMERIC(14, 4) NOT NULL CHECK (unit_cost_snapshot >= 0),
    total_cost          NUMERIC(14, 2) NOT NULL CHECK (total_cost >= 0),
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by          VARCHAR(100)   NOT NULL DEFAULT 'system',
    updated_by          VARCHAR(100)   NOT NULL DEFAULT 'system'
);

CREATE INDEX idx_mat_consumption_batch_id ON material_consumptions(production_batch_id);

CREATE TABLE mold_usages (
    id                  BIGSERIAL PRIMARY KEY,
    mold_id             BIGINT       NOT NULL REFERENCES molds(id),
    production_batch_id BIGINT       NOT NULL REFERENCES production_batches(id),
    cycles_run          INT          NOT NULL CHECK (cycles_run > 0),
    used_date           DATE         NOT NULL,
    shift               VARCHAR(30)  NOT NULL,
    notes               VARCHAR(300),
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by          VARCHAR(100) NOT NULL DEFAULT 'system'
);

CREATE INDEX idx_mold_usages_mold_id ON mold_usages(mold_id, created_at DESC);

CREATE TABLE mold_maintenances (
    id                  BIGSERIAL PRIMARY KEY,
    mold_id             BIGINT         NOT NULL REFERENCES molds(id),
    service_date        DATE           NOT NULL,
    maintenance_type    VARCHAR(50)    NOT NULL,
    cost                NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (cost >= 0),
    reset_cycle_counter BOOLEAN        NOT NULL DEFAULT FALSE,
    notes               VARCHAR(500),
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by          VARCHAR(100)   NOT NULL DEFAULT 'system',
    updated_by          VARCHAR(100)   NOT NULL DEFAULT 'system'
);

CREATE INDEX idx_mold_maintenances_mold_id ON mold_maintenances(mold_id, service_date DESC);
