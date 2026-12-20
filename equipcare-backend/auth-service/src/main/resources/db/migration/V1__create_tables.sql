-- =====================================================================
-- auth-service: V1 - create the tables.
-- Flyway runs this file ONE time, in schema "auth".
-- NEVER change this file after it has run. Add V2__....sql instead.
-- =====================================================================

-- Every person who can log in: employees (EMP-...) and external renters (EXT-...).
CREATE TABLE app_user (
    user_id        VARCHAR(20)  PRIMARY KEY,
    full_name      VARCHAR(120) NOT NULL,
    email          VARCHAR(150) NOT NULL UNIQUE,   -- always stored in lowercase
    phone_number   VARCHAR(30),
    password_hash  VARCHAR(100) NOT NULL,          -- BCrypt hash, never the real password
    role_id        VARCHAR(30)  NOT NULL,          -- role id from org-service (no foreign key across services)
    hospital_id    VARCHAR(20),                    -- NULL = central organization
    status         VARCHAR(20)  NOT NULL,          -- ACTIVE / INACTIVE
    created_at     TIMESTAMP    NOT NULL,
    updated_at     TIMESTAMP    NOT NULL
);

-- Extra details for external renters (one row per renter).
CREATE TABLE renter_profile (
    user_id            VARCHAR(20)  PRIMARY KEY REFERENCES app_user (user_id),
    organization_name  VARCHAR(150) NOT NULL,
    address            VARCHAR(300) NOT NULL,
    alternate_phone    VARCHAR(30),
    kyc_status         VARCHAR(20)  NOT NULL,      -- PENDING / VERIFIED
    created_at         TIMESTAMP    NOT NULL
);

-- Number generators for new ids (EMP-014, EXT-001 ...).
-- The database hands out each number only once, so two users can never get the same id.
CREATE SEQUENCE employee_id_seq START WITH 1;
CREATE SEQUENCE renter_id_seq START WITH 1;
