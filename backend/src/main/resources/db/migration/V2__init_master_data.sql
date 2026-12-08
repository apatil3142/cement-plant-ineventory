-- ============================================================================
-- V2: Phase 1 Master Data (Categories, Products, Raw Materials, BOM, Molds, Suppliers, Customers)
-- ============================================================================

CREATE TABLE product_categories (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(100) NOT NULL UNIQUE,
    description     VARCHAR(255),
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by      VARCHAR(100) NOT NULL DEFAULT 'system',
    updated_by      VARCHAR(100) NOT NULL DEFAULT 'system'
);

CREATE TABLE products (
    id              BIGSERIAL PRIMARY KEY,
    category_id     BIGINT         NOT NULL REFERENCES product_categories(id),
    sku             VARCHAR(50)    NOT NULL UNIQUE,
    name            VARCHAR(150)   NOT NULL,
    dimensions      VARCHAR(100),
    weight_kg       NUMERIC(10, 3),
    unit            VARCHAR(30)    NOT NULL DEFAULT 'PCS',
    selling_price   NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (selling_price >= 0),
    curing_days     INT            NOT NULL DEFAULT 0 CHECK (curing_days >= 0),
    hsn_code        VARCHAR(20),
    active          BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by      VARCHAR(100)   NOT NULL DEFAULT 'system',
    updated_by      VARCHAR(100)   NOT NULL DEFAULT 'system'
);

CREATE INDEX idx_products_category_id ON products(category_id);

CREATE TABLE raw_materials (
    id                      BIGSERIAL PRIMARY KEY,
    code                    VARCHAR(50)    NOT NULL UNIQUE,
    name                    VARCHAR(150)   NOT NULL,
    base_unit               VARCHAR(30)    NOT NULL,
    default_purchase_unit   VARCHAR(30),
    purchase_to_base_factor NUMERIC(14, 4) NOT NULL DEFAULT 1.0000 CHECK (purchase_to_base_factor > 0),
    min_stock_level         NUMERIC(14, 4) NOT NULL DEFAULT 0.0000 CHECK (min_stock_level >= 0),
    active                  BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by              VARCHAR(100)   NOT NULL DEFAULT 'system',
    updated_by              VARCHAR(100)   NOT NULL DEFAULT 'system'
);

CREATE TABLE product_bom_items (
    id              BIGSERIAL PRIMARY KEY,
    product_id      BIGINT         NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    raw_material_id BIGINT         NOT NULL REFERENCES raw_materials(id),
    qty_per_unit    NUMERIC(14, 6) NOT NULL CHECK (qty_per_unit > 0),
    notes           VARCHAR(255),
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by      VARCHAR(100)   NOT NULL DEFAULT 'system',
    updated_by      VARCHAR(100)   NOT NULL DEFAULT 'system',
    CONSTRAINT uk_product_bom_material UNIQUE (product_id, raw_material_id)
);

CREATE INDEX idx_product_bom_product_id ON product_bom_items(product_id);

CREATE TABLE molds (
    id                      BIGSERIAL PRIMARY KEY,
    plant_id                BIGINT       NOT NULL REFERENCES plants(id),
    mold_code               VARCHAR(50)  NOT NULL UNIQUE,
    name                    VARCHAR(120) NOT NULL,
    category                VARCHAR(80),
    cavity_capacity         INT          NOT NULL CHECK (cavity_capacity > 0),
    status                  VARCHAR(30)  NOT NULL DEFAULT 'AVAILABLE',
    condition               VARCHAR(30)  NOT NULL DEFAULT 'GOOD',
    total_cycles_used       INT          NOT NULL DEFAULT 0 CHECK (total_cycles_used >= 0),
    maintenance_cycle_limit INT          NOT NULL DEFAULT 50000 CHECK (maintenance_cycle_limit > 0),
    active                  BOOLEAN      NOT NULL DEFAULT TRUE,
    version                 BIGINT       NOT NULL DEFAULT 0,
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by              VARCHAR(100) NOT NULL DEFAULT 'system',
    updated_by              VARCHAR(100) NOT NULL DEFAULT 'system'
);

CREATE INDEX idx_molds_plant_id ON molds(plant_id);

CREATE TABLE mold_product_compatibility (
    mold_id         BIGINT NOT NULL REFERENCES molds(id) ON DELETE CASCADE,
    product_id      BIGINT NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    PRIMARY KEY (mold_id, product_id)
);

CREATE TABLE suppliers (
    id                  BIGSERIAL PRIMARY KEY,
    name                VARCHAR(150)   NOT NULL,
    contact_person      VARCHAR(120),
    phone               VARCHAR(30),
    email               VARCHAR(150),
    address             VARCHAR(300),
    tax_id              VARCHAR(50),
    outstanding_payable NUMERIC(14, 2) NOT NULL DEFAULT 0.00,
    active              BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by          VARCHAR(100)   NOT NULL DEFAULT 'system',
    updated_by          VARCHAR(100)   NOT NULL DEFAULT 'system'
);

CREATE TABLE customers (
    id                  BIGSERIAL PRIMARY KEY,
    name                VARCHAR(150)   NOT NULL,
    contact_person      VARCHAR(120),
    phone               VARCHAR(30),
    email               VARCHAR(150),
    address             VARCHAR(300),
    tax_id              VARCHAR(50),
    credit_limit        NUMERIC(14, 2) NOT NULL DEFAULT 0.00 CHECK (credit_limit >= 0),
    outstanding_balance NUMERIC(14, 2) NOT NULL DEFAULT 0.00,
    active              BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by          VARCHAR(100)   NOT NULL DEFAULT 'system',
    updated_by          VARCHAR(100)   NOT NULL DEFAULT 'system'
);

-- Seed common cement product categories
INSERT INTO product_categories (name, description, active) VALUES
    ('Solid Concrete Blocks', 'Standard load-bearing and partition solid concrete blocks (4", 6", 8")', TRUE),
    ('Hollow Concrete Blocks', 'Lightweight insulating hollow core cement blocks', TRUE),
    ('Interlocking Paver Blocks', 'Zig-zag, I-shape, and cosmic concrete paving blocks', TRUE),
    ('Kerb Stones & Slabs', 'Roadside kerb stones, cover slabs, and precast concrete units', TRUE)
ON CONFLICT (name) DO NOTHING;
