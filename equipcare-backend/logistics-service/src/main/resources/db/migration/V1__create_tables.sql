-- =====================================================================
-- logistics-service: V1 - create the tables (schema "logistics").
-- NEVER change this file after it has run. Add V2__....sql instead.
--
-- A logistics JOB is "please move this rental device" (to the renter, or back to the hospital).
-- When logistics assigns a driver, the job gets one DELIVERY row that follows the 5 stages and holds the
-- OTP (only its BCrypt hash, never the OTP itself).
-- Rentals, assets and hospitals live in other services, so they have no foreign keys here.
-- =====================================================================

-- The delivery drivers (and their vehicles).
CREATE TABLE delivery_personnel (
    personnel_id     VARCHAR(20)   PRIMARY KEY,                     -- DP-001
    full_name        VARCHAR(120)  NOT NULL,
    phone            VARCHAR(30)   NOT NULL,
    vehicle_number   VARCHAR(30)   NOT NULL,
    vehicle_type     VARCHAR(80),
    status           VARCHAR(20)   NOT NULL,                        -- AVAILABLE / BUSY / OFF_DUTY
    current_job_id   VARCHAR(20),                                   -- the job the driver is on (BUSY only)
    created_at       TIMESTAMP     NOT NULL,
    updated_at       TIMESTAMP     NOT NULL
);

-- One "move this device" job: RENTAL_DELIVERY (hospital -> renter) or RETURN_PICKUP (renter -> hospital).
CREATE TABLE logistics_job (
    job_id              VARCHAR(20)   PRIMARY KEY,                  -- LJ-000001
    job_type            VARCHAR(20)   NOT NULL,                     -- RENTAL_DELIVERY / RETURN_PICKUP
    priority            VARCHAR(10)   NOT NULL,                     -- URGENT / HIGH / NORMAL
    status              VARCHAR(20)   NOT NULL,                     -- PENDING_ASSIGNMENT / ASSIGNED / COMPLETED / CANCELLED
    rental_id           VARCHAR(20)   NOT NULL,
    rental_request_id   VARCHAR(20),
    return_id           VARCHAR(20),                                -- set for RETURN_PICKUP
    catalog_item_id     VARCHAR(20),
    asset_id            VARCHAR(30)   NOT NULL,
    equipment_name      VARCHAR(150),                               -- snapshot
    hospital_id         VARCHAR(20),                                -- owning hospital
    renter_id           VARCHAR(20)   NOT NULL,
    receiver_user_id    VARCHAR(20),                                -- the renter for a delivery (NULL = hospital manager)
    pickup_address      VARCHAR(300),
    drop_address        VARCHAR(300),
    expected_date       DATE,
    notes               VARCHAR(1000),
    created_at          TIMESTAMP     NOT NULL,
    updated_at          TIMESTAMP     NOT NULL
);

CREATE INDEX ix_logistics_job_rental ON logistics_job (rental_id);
CREATE INDEX ix_logistics_job_status ON logistics_job (status);

-- The trip of one job: driver, stage and the OTP handover.
CREATE TABLE delivery (
    delivery_id           VARCHAR(20)   PRIMARY KEY,                -- DLV-000001
    job_id                VARCHAR(20)   NOT NULL UNIQUE REFERENCES logistics_job (job_id),
    personnel_id          VARCHAR(20)   NOT NULL REFERENCES delivery_personnel (personnel_id),
    vehicle_number        VARCHAR(30)   NOT NULL,
    stage                 VARCHAR(30)   NOT NULL,                   -- PACKED / SHIPPED / IN_TRANSIT / REACHED_DESTINATION / DELIVERED
    expected_arrival_at   TIMESTAMP,
    otp_hash              VARCHAR(100),                             -- BCrypt hash of the OTP (the OTP itself is never stored)
    otp_sent_at           TIMESTAMP,
    otp_failed_attempts   INT           NOT NULL DEFAULT 0,
    otp_verified_at       TIMESTAMP,
    notes                 VARCHAR(1000),
    dispatched_at         TIMESTAMP     NOT NULL,
    delivered_at          TIMESTAMP,
    created_at            TIMESTAMP     NOT NULL,
    updated_at            TIMESTAMP     NOT NULL
);

-- Number generators for new ids. The database hands out each number only once.
CREATE SEQUENCE personnel_id_seq START WITH 1;
CREATE SEQUENCE job_id_seq START WITH 1;
CREATE SEQUENCE delivery_id_seq START WITH 1;
