-- =====================================================================
-- rental-service: V2 - Phase 6 (delivery, extensions, returns, recalls).
-- Never edit V1. This file only ADDS things.
--
-- New status values (rental: DISPATCHED, ACTIVE, RETURN_REQUESTED, RETURN_IN_TRANSIT, RETURNED_TO_HOSPITAL,
-- RETURNED_PENDING_CHECKS, RETURNED; rental_request: RECALLED) need no change: the columns are plain VARCHAR.
-- renter_id / hospital_id are copied onto the new tables so the lists can filter without joins.
-- =====================================================================

-- The logistics job that delivers the rental (LJ-000001), set when the rental is approved.
ALTER TABLE rental ADD COLUMN delivery_job_id VARCHAR(20);

-- A renter's request to keep the device longer. The owning Hospital Manager approves or rejects it.
CREATE TABLE rental_extension (
    extension_id         VARCHAR(20)   PRIMARY KEY,                    -- EXT-000001
    rental_id            VARCHAR(20)   NOT NULL REFERENCES rental (rental_id),
    renter_id            VARCHAR(20)   NOT NULL,
    hospital_id          VARCHAR(20),
    requested_end_date   DATE          NOT NULL,
    previous_end_date    DATE          NOT NULL,
    added_days           INT           NOT NULL CHECK (added_days > 0),
    added_cost           NUMERIC(12,2) NOT NULL,
    reason               VARCHAR(1000),
    status               VARCHAR(20)   NOT NULL,                       -- PENDING / APPROVED / REJECTED / CANCELLED
    decision_notes       VARCHAR(1000),
    decided_by           VARCHAR(20),
    decided_at           TIMESTAMP,
    requested_by         VARCHAR(20)   NOT NULL,
    created_at           TIMESTAMP     NOT NULL
);

CREATE INDEX ix_extension_rental ON rental_extension (rental_id);

-- The way back: a renter's return request, a hospital recall, or (Phase 7) the due date.
CREATE TABLE return_request (
    return_id                    VARCHAR(20)   PRIMARY KEY,            -- RET-000001
    rental_id                    VARCHAR(20)   NOT NULL REFERENCES rental (rental_id),
    renter_id                    VARCHAR(20)   NOT NULL,
    hospital_id                  VARCHAR(20),
    asset_id                     VARCHAR(30)   NOT NULL,
    return_type                  VARCHAR(20)   NOT NULL,               -- CUSTOMER_REQUEST / HOSPITAL_RECALL / AUTO_DUE_DATE
    status                       VARCHAR(30)   NOT NULL,               -- RETURN_REQUESTED / PICKUP_IN_TRANSIT / ...
    preferred_date               DATE,
    pickup_address               VARCHAR(300),
    reason                       VARCHAR(1000),
    pickup_job_id                VARCHAR(20),                          -- the logistics RETURN_PICKUP job
    receipt_condition            VARCHAR(20),                          -- EXCELLENT / GOOD / NEEDS_REPAIR / DAMAGED
    receipt_notes                VARCHAR(1000),
    received_by                  VARCHAR(20),
    received_at                  TIMESTAMP,
    post_return_ticket_id        VARCHAR(20),                          -- maintenance-service ticket (MT-...)
    post_return_sanitization_id  VARCHAR(20),                          -- maintenance-service sanitization request (SR-...)
    completed_at                 TIMESTAMP,
    created_by                   VARCHAR(20)   NOT NULL,
    created_at                   TIMESTAMP     NOT NULL,
    updated_at                   TIMESTAMP     NOT NULL
);

CREATE INDEX ix_return_rental ON return_request (rental_id);
CREATE INDEX ix_return_asset ON return_request (asset_id);

-- A Hospital Manager calls a rented device back early.
CREATE TABLE recall (
    recall_id     VARCHAR(20)   PRIMARY KEY,                           -- REC-000001
    rental_id     VARCHAR(20)   NOT NULL REFERENCES rental (rental_id),
    return_id     VARCHAR(20)   NOT NULL REFERENCES return_request (return_id),
    hospital_id   VARCHAR(20),
    reason        VARCHAR(1000) NOT NULL,
    urgency       VARCHAR(20)   NOT NULL,                              -- CRITICAL / HIGH / MEDIUM / LOW
    notes         VARCHAR(1000),
    recalled_by   VARCHAR(20)   NOT NULL,
    recalled_at   TIMESTAMP     NOT NULL
);

CREATE INDEX ix_recall_hospital ON recall (hospital_id);

CREATE SEQUENCE extension_id_seq START WITH 1;
CREATE SEQUENCE return_id_seq START WITH 1;
CREATE SEQUENCE recall_id_seq START WITH 1;
