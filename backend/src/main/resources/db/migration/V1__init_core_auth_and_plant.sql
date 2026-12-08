-- ============================================================================
-- V1: Core Multi-Plant, Authentication, RBAC & Session Token Schema
-- ============================================================================

CREATE TABLE plants (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(32)  NOT NULL UNIQUE,
    name            VARCHAR(120) NOT NULL,
    location        VARCHAR(255),
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by      VARCHAR(100) NOT NULL DEFAULT 'system',
    updated_by      VARCHAR(100) NOT NULL DEFAULT 'system'
);

CREATE TABLE roles (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(50)  NOT NULL UNIQUE,
    description     VARCHAR(255),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by      VARCHAR(100) NOT NULL DEFAULT 'system',
    updated_by      VARCHAR(100) NOT NULL DEFAULT 'system'
);

CREATE TABLE permissions (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(80)  NOT NULL UNIQUE,
    module          VARCHAR(50)  NOT NULL,
    description     VARCHAR(255)
);

CREATE TABLE role_permissions (
    role_id         BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id   BIGINT NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    plant_id        BIGINT       NOT NULL REFERENCES plants(id),
    username        VARCHAR(60)  NOT NULL UNIQUE,
    email           VARCHAR(150) NOT NULL UNIQUE,
    full_name       VARCHAR(120) NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by      VARCHAR(100) NOT NULL DEFAULT 'system',
    updated_by      VARCHAR(100) NOT NULL DEFAULT 'system'
);

CREATE INDEX idx_users_plant_id ON users(plant_id);

CREATE TABLE user_roles (
    user_id         BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id         BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE refresh_tokens (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash      VARCHAR(128) NOT NULL UNIQUE,
    expires_at      TIMESTAMPTZ  NOT NULL,
    revoked         BOOLEAN      NOT NULL DEFAULT FALSE,
    revoked_at      TIMESTAMPTZ,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens(user_id);

-- ============================================================================
-- Seed Default Plant (Plant #1)
-- ============================================================================
INSERT INTO plants (code, name, location, active)
VALUES ('PLANT-01', 'Main Cement Block Plant', 'Primary Yard', TRUE);

-- ============================================================================
-- Seed Standard Roles
-- ============================================================================
INSERT INTO roles (name, description) VALUES
    ('ADMIN', 'Full system administration and configuration access'),
    ('MANAGER', 'Plant operations management, production approval, and stock governance'),
    ('ACCOUNTANT', 'Financial ledgers, billing, payments, expenses, and P&L reporting'),
    ('INVENTORY_STAFF', 'Raw material receiving, finished goods yard management, and dispatches'),
    ('PRODUCTION_STAFF', 'Production order execution, raw material consumption, and mold usage logging');

-- ============================================================================
-- Seed Granular Module Permissions
-- ============================================================================
INSERT INTO permissions (code, module, description) VALUES
    -- Users & Plants
    ('USER_READ', 'AUTH', 'View users and roles'),
    ('USER_WRITE', 'AUTH', 'Create, edit, and deactivate users'),
    ('PLANT_READ', 'PLANT', 'View manufacturing plants'),
    ('PLANT_WRITE', 'PLANT', 'Create and update manufacturing plants'),

    -- Catalog (Products, Categories, BOM)
    ('PRODUCT_READ', 'CATALOG', 'View product categories, products, and BOM recipes'),
    ('PRODUCT_WRITE', 'CATALOG', 'Create and update categories, products, and BOM recipes'),

    -- Mold Management
    ('MOLD_READ', 'MOLD', 'View molds, usage history, and maintenance logs'),
    ('MOLD_WRITE', 'MOLD', 'Create and manage mold master records'),
    ('MOLD_MAINTENANCE_LOG', 'MOLD', 'Log mold usage and maintenance requests'),

    -- Raw Materials & Procurement
    ('RAW_MATERIAL_READ', 'RAW_MATERIAL', 'View raw materials, suppliers, purchases, and RM stock'),
    ('RAW_MATERIAL_WRITE', 'RAW_MATERIAL', 'Manage raw material master and suppliers'),
    ('RAW_MATERIAL_PURCHASE_CREATE', 'RAW_MATERIAL', 'Record raw material purchase entries'),
    ('RAW_MATERIAL_ADJUST_APPROVE', 'RAW_MATERIAL', 'Approve raw material stock adjustments'),

    -- Production
    ('PRODUCTION_READ', 'PRODUCTION', 'View production orders, batches, and consumption'),
    ('PRODUCTION_CREATE', 'PRODUCTION', 'Create production orders and log consumption/output'),
    ('PRODUCTION_APPROVE', 'PRODUCTION', 'Approve production batches to credit finished goods stock'),

    -- Finished Goods Inventory
    ('INVENTORY_READ', 'INVENTORY', 'View finished goods stock and ledger movements'),
    ('INVENTORY_CURING_RELEASE', 'INVENTORY', 'Release cured blocks to available stock'),
    ('INVENTORY_ADJUST_APPROVE', 'INVENTORY', 'Approve finished goods adjustments and damaged stock write-offs'),

    -- Sales & Dispatch
    ('SALES_READ', 'SALES', 'View customers, sales orders, and dispatches'),
    ('SALES_WRITE', 'SALES', 'Create and confirm sales orders'),
    ('SALES_DISPATCH', 'SALES', 'Dispatch reserved or direct sales orders'),

    -- Finance (Release 2 Ready)
    ('FINANCE_READ', 'FINANCE', 'View invoices, payments, and expenses'),
    ('FINANCE_WRITE', 'FINANCE', 'Manage invoices, payments, and expenses'),

    -- Dashboard & Reports
    ('DASHBOARD_VIEW', 'REPORTING', 'View operational dashboard'),
    ('REPORT_STOCK_VIEW', 'REPORTING', 'View stock, production, and consumption reports'),
    ('REPORT_FINANCE_VIEW', 'REPORTING', 'View financial ledgers and profit & loss reports');

-- ADMIN gets every permission
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p WHERE r.name = 'ADMIN';

-- MANAGER gets operational & reporting permissions (read-only on users)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'USER_READ', 'PLANT_READ',
    'PRODUCT_READ', 'PRODUCT_WRITE',
    'MOLD_READ', 'MOLD_WRITE', 'MOLD_MAINTENANCE_LOG',
    'RAW_MATERIAL_READ', 'RAW_MATERIAL_WRITE', 'RAW_MATERIAL_PURCHASE_CREATE', 'RAW_MATERIAL_ADJUST_APPROVE',
    'PRODUCTION_READ', 'PRODUCTION_CREATE', 'PRODUCTION_APPROVE',
    'INVENTORY_READ', 'INVENTORY_CURING_RELEASE', 'INVENTORY_ADJUST_APPROVE',
    'SALES_READ', 'SALES_WRITE', 'SALES_DISPATCH',
    'FINANCE_READ',
    'DASHBOARD_VIEW', 'REPORT_STOCK_VIEW', 'REPORT_FINANCE_VIEW'
) WHERE r.name = 'MANAGER';

-- ACCOUNTANT gets finance, reporting, and read access to operational data
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'PLANT_READ', 'PRODUCT_READ', 'MOLD_READ', 'RAW_MATERIAL_READ',
    'PRODUCTION_READ', 'INVENTORY_READ', 'SALES_READ',
    'FINANCE_READ', 'FINANCE_WRITE',
    'DASHBOARD_VIEW', 'REPORT_STOCK_VIEW', 'REPORT_FINANCE_VIEW'
) WHERE r.name = 'ACCOUNTANT';

-- INVENTORY_STAFF gets RM purchases, FG curing release, and sales dispatch
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'PLANT_READ', 'PRODUCT_READ', 'MOLD_READ',
    'RAW_MATERIAL_READ', 'RAW_MATERIAL_PURCHASE_CREATE',
    'PRODUCTION_READ',
    'INVENTORY_READ', 'INVENTORY_CURING_RELEASE',
    'SALES_READ', 'SALES_DISPATCH',
    'DASHBOARD_VIEW', 'REPORT_STOCK_VIEW'
) WHERE r.name = 'INVENTORY_STAFF';

-- PRODUCTION_STAFF gets production execution & mold usage
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'PLANT_READ', 'PRODUCT_READ',
    'MOLD_READ', 'MOLD_MAINTENANCE_LOG',
    'RAW_MATERIAL_READ',
    'PRODUCTION_READ', 'PRODUCTION_CREATE',
    'INVENTORY_READ',
    'DASHBOARD_VIEW', 'REPORT_STOCK_VIEW'
) WHERE r.name = 'PRODUCTION_STAFF';
