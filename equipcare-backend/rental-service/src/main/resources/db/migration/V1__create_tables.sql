-- =====================================================================
-- rental-service: V1 - create the tables (schema "rental").
-- NEVER change this file after it has run. Add V2__....sql instead.
--
-- Every catalog item is a REAL equipment asset of inventory-service (asset_id, required + unique).
-- Name, model, serial and readiness are read from inventory-service; here we only keep the rental terms.
-- The asset and the hospitals live in other services, so they have no foreign keys here.
-- =====================================================================

-- One rentable device offered to external renters.
CREATE TABLE catalog_item (
    catalog_item_id     VARCHAR(20)   PRIMARY KEY,                     -- RC-000001
    asset_id            VARCHAR(30)   NOT NULL UNIQUE,                 -- EQ-DGN-000101 (must be RENTAL_POOL)
    hospital_id         VARCHAR(20),                                   -- owner, copied from the asset (NULL = central)
    rental_category     VARCHAR(30)   NOT NULL,                        -- IMAGING / RESPIRATORY / ...
    display_name        VARCHAR(150)  NOT NULL,
    daily_rate          NUMERIC(12,2) NOT NULL CHECK (daily_rate > 0),
    security_deposit    NUMERIC(12,2) NOT NULL CHECK (security_deposit >= 0),
    min_rental_days     INT           NOT NULL CHECK (min_rental_days >= 1),
    delivery_available  BOOLEAN       NOT NULL,
    tag                 VARCHAR(80),
    description         VARCHAR(1000),
    catalog_status      VARCHAR(30)   NOT NULL,                        -- AVAILABLE / RESERVED / RENTED / ...
    published           BOOLEAN       NOT NULL,
    version             BIGINT        NOT NULL DEFAULT 0,              -- optimistic lock (JPA @Version)
    created_by          VARCHAR(20),
    created_at          TIMESTAMP     NOT NULL,
    updated_at          TIMESTAMP     NOT NULL
);

CREATE INDEX ix_catalog_item_hospital ON catalog_item (hospital_id);

-- A renter's cart: one row per (renter, catalog item).
CREATE TABLE cart_item (
    cart_item_id     BIGSERIAL    PRIMARY KEY,
    user_id          VARCHAR(20)  NOT NULL,
    catalog_item_id  VARCHAR(20)  NOT NULL REFERENCES catalog_item (catalog_item_id),
    added_at         TIMESTAMP    NOT NULL,
    CONSTRAINT uq_cart_user_item UNIQUE (user_id, catalog_item_id)
);

-- A renter's request to rent one catalog item for a date range. Rates are SNAPSHOTS taken at submit time.
CREATE TABLE rental_request (
    request_id          VARCHAR(20)   PRIMARY KEY,                     -- RR-000001
    contract_no         VARCHAR(20)   NOT NULL UNIQUE,                 -- CNT-000001
    renter_id           VARCHAR(20)   NOT NULL,
    renter_name         VARCHAR(120),                                  -- snapshot of the renter's name
    catalog_item_id     VARCHAR(20)   NOT NULL REFERENCES catalog_item (catalog_item_id),
    asset_id            VARCHAR(30)   NOT NULL,
    hospital_id         VARCHAR(20),
    facility_name       VARCHAR(150),
    delivery_address    VARCHAR(300),
    start_date          DATE          NOT NULL,
    end_date            DATE          NOT NULL,
    duration_days       INT           NOT NULL,
    daily_rate          NUMERIC(12,2) NOT NULL,
    rental_cost         NUMERIC(12,2) NOT NULL,
    security_deposit    NUMERIC(12,2) NOT NULL,
    status              VARCHAR(20)   NOT NULL,                        -- PENDING / APPROVED / REJECTED / CANCELLED
    notes               VARCHAR(1000),
    decision_notes      VARCHAR(1000),
    decided_by          VARCHAR(20),
    decided_at          TIMESTAMP,
    created_at          TIMESTAMP     NOT NULL,
    updated_at          TIMESTAMP     NOT NULL,
    CONSTRAINT ck_request_dates CHECK (end_date >= start_date)
);

CREATE INDEX ix_rental_request_renter ON rental_request (renter_id);
CREATE INDEX ix_rental_request_hospital ON rental_request (hospital_id);

-- An approved request becomes a rental (Phase 5: always AWAITING_DISPATCH; Phase 6 moves it on).
CREATE TABLE rental (
    rental_id          VARCHAR(20)   PRIMARY KEY,                      -- RNT-000001
    request_id         VARCHAR(20)   NOT NULL UNIQUE REFERENCES rental_request (request_id),
    contract_no        VARCHAR(20)   NOT NULL UNIQUE,
    renter_id          VARCHAR(20)   NOT NULL,
    renter_name        VARCHAR(120),
    catalog_item_id    VARCHAR(20)   NOT NULL REFERENCES catalog_item (catalog_item_id),
    asset_id           VARCHAR(30)   NOT NULL,
    hospital_id        VARCHAR(20),
    facility_name      VARCHAR(150),
    delivery_address   VARCHAR(300),
    start_date         DATE          NOT NULL,
    end_date           DATE          NOT NULL,
    total_cost         NUMERIC(12,2) NOT NULL,
    status             VARCHAR(30)   NOT NULL,
    created_at         TIMESTAMP     NOT NULL,
    updated_at         TIMESTAMP     NOT NULL
);

CREATE INDEX ix_rental_renter ON rental (renter_id);
CREATE INDEX ix_rental_hospital ON rental (hospital_id);

-- Number generators for new ids. The database hands out each number only once.
CREATE SEQUENCE catalog_item_id_seq START WITH 1;
CREATE SEQUENCE rental_request_id_seq START WITH 1;
CREATE SEQUENCE contract_no_seq START WITH 1;
CREATE SEQUENCE rental_id_seq START WITH 1;
