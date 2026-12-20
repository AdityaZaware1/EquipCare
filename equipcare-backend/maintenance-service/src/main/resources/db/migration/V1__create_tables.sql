-- =====================================================================
-- maintenance-service: V1 - create the tables (schema "maintenance").
-- NEVER change this file after it has run. Add V2__....sql instead.
--
-- Every table keeps a SNAPSHOT of equipment_name and serial_number (copied from inventory-service
-- when the row is saved), so the lists never need extra calls to inventory-service.
-- The asset itself lives in inventory-service, so asset_id has no foreign key here.
-- =====================================================================

-- One maintenance job on an asset (preventive service or a repair).
CREATE TABLE maintenance_record (
    maintenance_id    VARCHAR(20)   PRIMARY KEY,                    -- MNT-000001
    asset_id          VARCHAR(30)   NOT NULL,
    hospital_id       VARCHAR(20),                                  -- where the asset was (NULL = central)
    equipment_name    VARCHAR(150),
    serial_number     VARCHAR(100),
    maintenance_type  VARCHAR(20)   NOT NULL,                       -- PREVENTIVE / CORRECTIVE
    outcome_status    VARCHAR(20)   NOT NULL,                       -- CLEARED / IN_PROGRESS / SCHEDULED / REQUIRED
    cost              NUMERIC(12,2) NOT NULL DEFAULT 0,
    notes             VARCHAR(1000),
    technician_id     VARCHAR(20),
    ticket_id         VARCHAR(20),                                  -- set when the job belongs to a ticket
    performed_at      TIMESTAMP     NOT NULL
);

-- One calibration of an asset.
CREATE TABLE calibration_record (
    calibration_id    VARCHAR(20)   PRIMARY KEY,                    -- CAL-000001
    asset_id          VARCHAR(30)   NOT NULL,
    hospital_id       VARCHAR(20),
    equipment_name    VARCHAR(150),
    serial_number     VARCHAR(100),
    result_status     VARCHAR(20)   NOT NULL,                       -- VALID / DUE_SOON / EXPIRED / PENDING
    certificate_no    VARCHAR(60)   UNIQUE,                         -- required for VALID / DUE_SOON
    next_due_date     DATE,
    notes             VARCHAR(1000),
    technician_id     VARCHAR(20),
    performed_at      TIMESTAMP     NOT NULL
);

-- One safety inspection of an asset.
CREATE TABLE inspection_record (
    inspection_id     VARCHAR(20)   PRIMARY KEY,                    -- INSP-000001
    asset_id          VARCHAR(30)   NOT NULL,
    hospital_id       VARCHAR(20),
    equipment_name    VARCHAR(150),
    serial_number     VARCHAR(100),
    result            VARCHAR(20)   NOT NULL,                       -- PASSED / FAILED / PENDING
    checklist_score   INT           CHECK (checklist_score BETWEEN 0 AND 100),
    notes             VARCHAR(1000),
    inspector_id      VARCHAR(20),
    performed_at      TIMESTAMP     NOT NULL
);

-- A "please repair this" ticket raised by a hospital (later also renters, returns, schedulers).
CREATE TABLE maintenance_ticket (
    ticket_id               VARCHAR(20)   PRIMARY KEY,              -- MT-000001
    asset_id                VARCHAR(30)   NOT NULL,
    hospital_id             VARCHAR(20),
    equipment_name          VARCHAR(150),
    serial_number           VARCHAR(100),
    source                  VARCHAR(30)   NOT NULL,                 -- HOSPITAL_MANAGER / RENTER / POST_RETURN / RECEIPT_REJECTED / AUTO_SCHEDULER
    rental_id               VARCHAR(30),                            -- Phase 6
    raised_by_user_id       VARCHAR(20)   NOT NULL,
    raised_by_role          VARCHAR(30)   NOT NULL,
    contact_phone           VARCHAR(30),
    issue                   VARCHAR(200)  NOT NULL,
    description             VARCHAR(1000),
    expected_date           DATE,
    status                  VARCHAR(20)   NOT NULL,                 -- OPEN / IN_PROGRESS / COMPLETED
    assigned_technician_id  VARCHAR(20),
    certificate_no          VARCHAR(20)   UNIQUE,                   -- MCERT-000001, issued on certification
    certified_condition     VARCHAR(20),                            -- EXCELLENT / GOOD
    completed_at            TIMESTAMP,
    rating                  INT           CHECK (rating BETWEEN 1 AND 5),
    feedback                VARCHAR(1000),
    created_at              TIMESTAMP     NOT NULL,
    updated_at              TIMESTAMP     NOT NULL
);

-- A "please clean this" request.
CREATE TABLE sanitization_request (
    request_id          VARCHAR(20)   PRIMARY KEY,                  -- SR-000001
    asset_id            VARCHAR(30)   NOT NULL,
    hospital_id         VARCHAR(20),
    equipment_name      VARCHAR(150),
    serial_number       VARCHAR(100),
    source              VARCHAR(30)   NOT NULL,                     -- HOSPITAL_MANAGER / RENTER / POST_USE / POST_RETURN / AUTO_SCHEDULER
    rental_id           VARCHAR(30),                                -- Phase 6
    raised_by_user_id   VARCHAR(20),
    preferred_date      DATE,
    reason              VARCHAR(500),
    notes               VARCHAR(1000),
    status              VARCHAR(20)   NOT NULL,                     -- PENDING / COMPLETED
    certificate_no      VARCHAR(20),                                -- the SAN- certificate that completed it
    created_at          TIMESTAMP     NOT NULL,
    completed_at        TIMESTAMP
);

-- A sanitization certificate (one cleaning of one asset).
CREATE TABLE sanitization_record (
    sanitization_id   VARCHAR(20)   PRIMARY KEY,                    -- SREC-000001
    certificate_no    VARCHAR(20)   NOT NULL UNIQUE,                -- SAN-000001
    asset_id          VARCHAR(30)   NOT NULL,
    hospital_id       VARCHAR(20),
    equipment_name    VARCHAR(150),
    serial_number     VARCHAR(100),
    request_id        VARCHAR(20)   REFERENCES sanitization_request (request_id),
    protocol          VARCHAR(200)  NOT NULL,
    asset_condition   VARCHAR(20),
    notes             VARCHAR(1000),
    performed_by      VARCHAR(20),
    performed_at      TIMESTAMP     NOT NULL
);

CREATE INDEX ix_maintenance_record_asset ON maintenance_record (asset_id);
CREATE INDEX ix_calibration_record_asset ON calibration_record (asset_id);
CREATE INDEX ix_inspection_record_asset ON inspection_record (asset_id);
CREATE INDEX ix_ticket_asset ON maintenance_ticket (asset_id);
CREATE INDEX ix_sanitization_request_asset ON sanitization_request (asset_id);
CREATE INDEX ix_sanitization_record_asset ON sanitization_record (asset_id);

-- Number generators for new ids and certificate numbers (never "count + 1").
CREATE SEQUENCE maintenance_id_seq START WITH 1;
CREATE SEQUENCE calibration_id_seq START WITH 1;
CREATE SEQUENCE inspection_id_seq START WITH 1;
CREATE SEQUENCE ticket_id_seq START WITH 1;
CREATE SEQUENCE maintenance_certificate_seq START WITH 1;
CREATE SEQUENCE sanitization_request_id_seq START WITH 1;
CREATE SEQUENCE sanitization_record_id_seq START WITH 1;
CREATE SEQUENCE sanitization_certificate_seq START WITH 1;
