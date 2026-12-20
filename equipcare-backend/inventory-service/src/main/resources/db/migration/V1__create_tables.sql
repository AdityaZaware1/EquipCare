-- =====================================================================
-- inventory-service: V1 - create the tables.
-- Flyway runs this file ONE time, in schema "inventory".
-- NEVER change this file after it has run. Add V2__....sql instead.
-- =====================================================================

-- Equipment categories, for example "Critical Care Equipment" (code VNT).
CREATE TABLE equipment_category (
    category_id                         VARCHAR(20)  PRIMARY KEY,   -- CAT-CRIT (seed) or CAT-001 (new)
    category_name                       VARCHAR(120) NOT NULL UNIQUE,
    category_code                       VARCHAR(5)   NOT NULL UNIQUE, -- uppercase, used inside asset ids (EQ-VNT-000001)
    description                         VARCHAR(500),
    calibration_applicable              BOOLEAN      NOT NULL,
    maintenance_applicable              BOOLEAN      NOT NULL,
    default_maintenance_interval_days   INT          NOT NULL,
    default_calibration_interval_days   INT          NOT NULL,       -- 0 when calibration does not apply
    pool_split_fixed_pct                INT          NOT NULL,
    pool_split_sharing_pct              INT          NOT NULL,
    pool_split_rental_pct               INT          NOT NULL,       -- the 3 splits always total 100
    status                              VARCHAR(20)  NOT NULL,       -- ACTIVE / INACTIVE
    created_at                          TIMESTAMP    NOT NULL,
    updated_at                          TIMESTAMP    NOT NULL
);

-- Equipment models (a make + model number inside a category).
CREATE TABLE equipment_model (
    model_id                            VARCHAR(20)  PRIMARY KEY,   -- MOD-001
    category_id                         VARCHAR(20)  NOT NULL REFERENCES equipment_category (category_id),
    equipment_name                      VARCHAR(150) NOT NULL,
    manufacturer                        VARCHAR(120) NOT NULL,
    model_number                        VARCHAR(120) NOT NULL,
    description                         VARCHAR(500),
    specifications                      TEXT,
    default_lifespan_years              INT,
    default_maintenance_interval_days   INT,
    default_calibration_interval_days   INT,
    status                              VARCHAR(20)  NOT NULL,       -- ACTIVE / INACTIVE
    created_at                          TIMESTAMP    NOT NULL,
    updated_at                          TIMESTAMP    NOT NULL,
    CONSTRAINT uq_model_manufacturer_number UNIQUE (manufacturer, model_number)
);

-- One row per physical device. Assets are never deleted (retired instead).
CREATE TABLE equipment_asset (
    asset_id                        VARCHAR(30)   PRIMARY KEY,      -- EQ-VNT-000013
    model_id                        VARCHAR(20)   NOT NULL REFERENCES equipment_model (model_id),
    serial_number                   VARCHAR(100)  NOT NULL,         -- stored as typed
    ownership_type                  VARCHAR(30)   NOT NULL,         -- CENTRAL_ORGANIZATION
    current_hospital_id             VARCHAR(20),                    -- NULL = central warehouse (hospital lives in org-service)
    location_label                  VARCHAR(150),
    pool_type                       VARCHAR(30)   NOT NULL,
    designated_reserve_hospital_id  VARCHAR(20),
    operational_status              VARCHAR(30)   NOT NULL,
    maintenance_status              VARCHAR(30)   NOT NULL,
    calibration_status              VARCHAR(30)   NOT NULL,
    inspection_status               VARCHAR(30)   NOT NULL,
    sanitization_status             VARCHAR(30)   NOT NULL,
    asset_condition                 VARCHAR(30)   NOT NULL,
    custody_status                  VARCHAR(30)   NOT NULL,
    maintenance_required            BOOLEAN       NOT NULL,
    calibration_required            BOOLEAN       NOT NULL,
    inspection_required             BOOLEAN       NOT NULL,
    maintenance_interval_days       INT,
    calibration_interval_days       INT,
    purchase_date                   DATE,
    purchase_cost                   NUMERIC(12,2),
    supplier_name                   VARCHAR(150),
    warranty_expiry_date            DATE,
    invoice_reference               VARCHAR(150),
    last_maintenance_date           DATE,
    next_maintenance_date           DATE,
    last_calibration_date           DATE,
    next_calibration_date           DATE,
    last_inspection_date            DATE,
    last_sanitized_date             DATE,
    current_allocation_id           VARCHAR(30),                    -- used from Phase 3
    created_by                      VARCHAR(20),
    created_at                      TIMESTAMP     NOT NULL,
    updated_at                      TIMESTAMP     NOT NULL
);

-- Serial numbers are unique WITHOUT looking at upper/lower case ("sn-1" and "SN-1" are the same device).
CREATE UNIQUE INDEX uq_asset_serial_number_lower ON equipment_asset (lower(serial_number));
CREATE INDEX ix_asset_current_hospital ON equipment_asset (current_hospital_id);
CREATE INDEX ix_asset_model ON equipment_asset (model_id);

-- Minimum stock a hospital must always keep (for one category, or one model of it).
CREATE TABLE hospital_reserve (
    reserve_id          VARCHAR(20)  PRIMARY KEY,                   -- RES-001
    hospital_id         VARCHAR(20)  NOT NULL,
    category_id         VARCHAR(20)  NOT NULL REFERENCES equipment_category (category_id),
    model_id            VARCHAR(20)  REFERENCES equipment_model (model_id),   -- NULL = whole category
    minimum_quantity    INT          NOT NULL,
    reserve_percentage  INT          NOT NULL,                      -- 0 - 100
    criticality         VARCHAR(20)  NOT NULL,
    effective_date      DATE         NOT NULL,
    approved_by         VARCHAR(20),
    status              VARCHAR(20)  NOT NULL,
    created_at          TIMESTAMP    NOT NULL,
    updated_at          TIMESTAMP    NOT NULL
);

-- Life story of each asset (registered, reclassified, in use, retired ...).
CREATE TABLE asset_history (
    history_id        VARCHAR(20)  PRIMARY KEY,                     -- HIST-000001
    asset_id          VARCHAR(30)  NOT NULL REFERENCES equipment_asset (asset_id),
    event_type        VARCHAR(40)  NOT NULL,
    from_hospital_id  VARCHAR(20),
    to_hospital_id    VARCHAR(20),
    reference_id      VARCHAR(150),
    notes             VARCHAR(1000),
    performed_by      VARCHAR(20),
    event_at          TIMESTAMP    NOT NULL
);

CREATE INDEX ix_history_asset ON asset_history (asset_id);

-- Money spent (Phase 2: buying equipment. Later phases add transport and maintenance costs).
CREATE TABLE expense (
    expense_id    VARCHAR(20)   PRIMARY KEY,                        -- EXP-000001
    expense_type  VARCHAR(30)   NOT NULL,
    cost_center   VARCHAR(30)   NOT NULL,
    asset_id      VARCHAR(30)   REFERENCES equipment_asset (asset_id),
    hospital_id   VARCHAR(20),
    transfer_id   VARCHAR(30),                                      -- used from Phase 3
    amount        NUMERIC(12,2) NOT NULL,
    currency      VARCHAR(10)   NOT NULL,
    expense_date  DATE          NOT NULL,
    description   VARCHAR(500),
    created_at    TIMESTAMP     NOT NULL
);

-- Number generators for new ids. The database hands out each number only once.
CREATE SEQUENCE category_id_seq START WITH 1;
CREATE SEQUENCE model_id_seq START WITH 1;
CREATE SEQUENCE asset_number_seq START WITH 1;   -- one counter for ALL asset ids (EQ-VNT-000013, EQ-MON-000014 ...)
CREATE SEQUENCE reserve_id_seq START WITH 1;
CREATE SEQUENCE history_id_seq START WITH 1;
CREATE SEQUENCE expense_id_seq START WITH 1;
