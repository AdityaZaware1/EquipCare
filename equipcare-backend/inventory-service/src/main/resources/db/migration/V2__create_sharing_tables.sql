-- =====================================================================
-- inventory-service: V2 - tables for the internal sharing workflow (Phase 3).
--   equipment_request -> allocation (+ allocation_item) -> transfer
-- NEVER change this file after it has run. Add V3__....sql instead.
-- =====================================================================

-- A hospital asks for equipment. One item (one model) per request.
CREATE TABLE equipment_request (
    request_id              VARCHAR(20)   PRIMARY KEY,              -- REQ-000001
    hospital_id             VARCHAR(20)   NOT NULL,                 -- the hospital that asks (lives in org-service)
    requested_by            VARCHAR(20)   NOT NULL,                 -- employee id of the Hospital Manager
    model_id                VARCHAR(20)   NOT NULL REFERENCES equipment_model (model_id),
    category_id             VARCHAR(20)   NOT NULL REFERENCES equipment_category (category_id),
    quantity                INT           NOT NULL,
    fulfilled_quantity      INT           NOT NULL DEFAULT 0,       -- units already allocated
    priority                VARCHAR(20)   NOT NULL,                 -- URGENT / HIGH / NORMAL
    purpose                 VARCHAR(500)  NOT NULL,
    required_by             DATE          NOT NULL,
    special_specifications  VARCHAR(1000),
    notes                   VARCHAR(1000),
    status                  VARCHAR(30)   NOT NULL,                 -- PENDING, APPROVED ...
    decision_notes          VARCHAR(1000),
    decided_by              VARCHAR(20),
    decided_at              TIMESTAMP,
    created_at              TIMESTAMP     NOT NULL,
    updated_at              TIMESTAMP     NOT NULL
);

CREATE INDEX ix_request_hospital ON equipment_request (hospital_id);
CREATE INDEX ix_request_status ON equipment_request (status);

-- The Inventory Manager's answer: "these assets from this source go to that hospital".
-- One allocation per source (a request can get assets from 2 sources = 2 allocations).
CREATE TABLE allocation (
    allocation_id            VARCHAR(20)  PRIMARY KEY,              -- ALLOC-000001
    request_id               VARCHAR(20)  NOT NULL REFERENCES equipment_request (request_id),
    source_hospital_id       VARCHAR(20),                           -- NULL = central warehouse
    destination_hospital_id  VARCHAR(20)  NOT NULL,
    model_id                 VARCHAR(20)  NOT NULL REFERENCES equipment_model (model_id),
    allocated_by             VARCHAR(20)  NOT NULL,
    allocation_date          DATE         NOT NULL,
    expected_delivery_date   DATE,
    status                   VARCHAR(30)  NOT NULL,                 -- PENDING_DISPATCH, IN_TRANSIT ...
    notes                    VARCHAR(1000),
    created_at               TIMESTAMP    NOT NULL,
    updated_at               TIMESTAMP    NOT NULL
);

CREATE INDEX ix_allocation_request ON allocation (request_id);

-- Which assets belong to an allocation.
CREATE TABLE allocation_item (
    allocation_id  VARCHAR(20)  NOT NULL REFERENCES allocation (allocation_id),
    asset_id       VARCHAR(30)  NOT NULL REFERENCES equipment_asset (asset_id),
    PRIMARY KEY (allocation_id, asset_id)
);

-- The physical move done by the logistics team. Exactly one transfer per allocation.
-- Its assets are the allocation's items.
CREATE TABLE transfer (
    transfer_id              VARCHAR(20)   PRIMARY KEY,             -- TRF-000001
    allocation_id            VARCHAR(20)   NOT NULL UNIQUE REFERENCES allocation (allocation_id),
    source_hospital_id       VARCHAR(20),                           -- NULL = central warehouse
    destination_hospital_id  VARCHAR(20)   NOT NULL,
    logistics_user_id        VARCHAR(20),
    vehicle_details          VARCHAR(200),
    pickup_date              DATE,
    dispatched_at            TIMESTAMP,
    expected_delivery_date   DATE,
    delivered_at             TIMESTAMP,
    delivery_condition       VARCHAR(20),                           -- GOOD / DAMAGED (said by logistics)
    transport_cost           NUMERIC(12,2),
    received_at              TIMESTAMP,
    received_by              VARCHAR(20),
    receiving_condition      VARCHAR(20),                           -- GOOD / DAMAGED (said by the hospital)
    receipt_notes            VARCHAR(1000),
    exception_type           VARCHAR(20),                           -- LOST / DAMAGED / DELAYED / OTHER
    exception_reason         VARCHAR(1000),
    status                   VARCHAR(30)   NOT NULL,
    created_at               TIMESTAMP     NOT NULL,
    updated_at               TIMESTAMP     NOT NULL
);

CREATE INDEX ix_transfer_status ON transfer (status);
CREATE INDEX ix_transfer_destination ON transfer (destination_hospital_id);

-- An asset that is promised to an allocation points to it.
ALTER TABLE equipment_asset
    ADD CONSTRAINT fk_asset_current_allocation
    FOREIGN KEY (current_allocation_id) REFERENCES allocation (allocation_id);

-- Number generators for the new ids.
CREATE SEQUENCE request_id_seq START WITH 1;
CREATE SEQUENCE allocation_id_seq START WITH 1;
CREATE SEQUENCE transfer_id_seq START WITH 1;
