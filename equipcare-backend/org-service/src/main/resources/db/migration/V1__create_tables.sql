-- =====================================================================
-- org-service: V1 - create the tables.
-- Flyway runs this file ONE time, in schema "org".
-- NEVER change this file after it has run. Add V2__....sql instead.
-- =====================================================================

-- Hospital branches of the network.
CREATE TABLE hospital (
    hospital_id               VARCHAR(20)  PRIMARY KEY,       -- HOSP-001
    hospital_name             VARCHAR(150) NOT NULL,
    hospital_code             VARCHAR(20)  NOT NULL UNIQUE,   -- always uppercase, e.g. MCGH
    address                   VARCHAR(300) NOT NULL,
    city                      VARCHAR(100) NOT NULL,
    state                     VARCHAR(100) NOT NULL,
    contact_phone             VARCHAR(30),
    email                     VARCHAR(150),
    distance_from_central_km  INT          NOT NULL,
    status                    VARCHAR(20)  NOT NULL,          -- ACTIVE / INACTIVE
    created_at                TIMESTAMP    NOT NULL,
    updated_at                TIMESTAMP    NOT NULL
);

-- User roles (the 7 built-in ones + any the admin creates).
CREATE TABLE role (
    role_id      VARCHAR(30)  PRIMARY KEY,                    -- ROLE-ADMIN, ROLE-008 ...
    role_name    VARCHAR(100) NOT NULL UNIQUE,
    description  VARCHAR(500),
    status       VARCHAR(20)  NOT NULL,                       -- ACTIVE / INACTIVE
    created_at   TIMESTAMP    NOT NULL,
    updated_at   TIMESTAMP    NOT NULL
);

-- The permissions of each role (one row per role + permission).
CREATE TABLE role_permission (
    role_id     VARCHAR(30) NOT NULL REFERENCES role (role_id),
    permission  VARCHAR(60) NOT NULL,
    PRIMARY KEY (role_id, permission)
);

-- Platform policies. There is always exactly ONE row, with setting_id = 1.
CREATE TABLE system_setting (
    setting_id                   INT          PRIMARY KEY,
    organization_name            VARCHAR(150) NOT NULL,
    ownership_model              VARCHAR(50)  NOT NULL,
    external_rental_enabled      BOOLEAN      NOT NULL,
    auto_return_on_transfer      BOOLEAN      NOT NULL,
    calibration_warning_days     INT          NOT NULL,
    pool_ratio_fixed_reserve     INT          NOT NULL,
    pool_ratio_internal_sharing  INT          NOT NULL,
    pool_ratio_rental            INT          NOT NULL,
    cost_allocation_policy       VARCHAR(50)  NOT NULL,
    central_storage_name         VARCHAR(150) NOT NULL,
    updated_at                   TIMESTAMP    NOT NULL,
    updated_by                   VARCHAR(20)
);

-- Audit trail: who did what, and when. Rows are only added, never changed.
CREATE TABLE audit_log (
    audit_id        VARCHAR(20)  PRIMARY KEY,                 -- AUD-000001
    created_at      TIMESTAMP    NOT NULL,
    actor_id        VARCHAR(20)  NOT NULL,                    -- user id from the JWT
    actor_role      VARCHAR(30)  NOT NULL,
    action          VARCHAR(60)  NOT NULL,                    -- e.g. HOSPITAL_CREATED
    entity_type     VARCHAR(40)  NOT NULL,                    -- e.g. hospital
    entity_id       VARCHAR(40),
    summary         VARCHAR(500),
    source_service  VARCHAR(40)  NOT NULL                     -- e.g. org-service
);

-- Notifications shown in the bell. Empty target columns mean "everyone".
CREATE TABLE notification (
    notification_id     VARCHAR(20)  PRIMARY KEY,             -- NOTIF-000001
    target_roles        VARCHAR(300),                         -- comma-separated role ids, NULL = all roles
    target_hospital_id  VARCHAR(20),                          -- NULL = all hospitals
    target_user_id      VARCHAR(20),                          -- NULL = all users
    severity            VARCHAR(20)  NOT NULL,                -- INFO / WARNING / URGENT
    title               VARCHAR(150) NOT NULL,
    message             VARCHAR(1000) NOT NULL,
    link_path           VARCHAR(200),                         -- React route, e.g. /admin/hospitals
    reference_id        VARCHAR(40),
    created_at          TIMESTAMP    NOT NULL
);

-- Which user has read which notification. "Read" is now per user
-- (the prototype had one shared "read" flag for everybody).
CREATE TABLE notification_read (
    notification_id  VARCHAR(20) NOT NULL REFERENCES notification (notification_id),
    user_id          VARCHAR(20) NOT NULL,
    read_at          TIMESTAMP   NOT NULL,
    PRIMARY KEY (notification_id, user_id)
);

-- Number generators for new ids. The database hands out each number only once.
CREATE SEQUENCE hospital_id_seq START WITH 1;
CREATE SEQUENCE role_id_seq START WITH 1;
CREATE SEQUENCE audit_id_seq START WITH 1;
CREATE SEQUENCE notification_id_seq START WITH 1;
