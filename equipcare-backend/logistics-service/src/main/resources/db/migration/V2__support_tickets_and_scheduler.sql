-- =====================================================================
-- logistics-service: V2 - Phase 7 (support tickets, background job OVERDUE_DELIVERY_CHECK).
-- Never edit V1. This file only ADDS things.
-- =====================================================================

-- A problem with a delivery or pickup: raised by Logistics staff, by a renter (own delivery / rental)
-- or by the overdue-delivery job. Resolved by Logistics. It never holds OTP data.
CREATE TABLE support_ticket (
    ticket_id             VARCHAR(20)    PRIMARY KEY,                -- ST-000001
    delivery_id           VARCHAR(20),
    job_id                VARCHAR(20),
    rental_id             VARCHAR(20),
    equipment_name        VARCHAR(150),                              -- snapshot
    hospital_id           VARCHAR(20),
    renter_id             VARCHAR(20),
    category              VARCHAR(20)    NOT NULL,                   -- OTP_ISSUE / DELAY / DAMAGE / ADDRESS_ISSUE / OTHER
    priority              VARCHAR(10)    NOT NULL,                   -- URGENT / HIGH / NORMAL / LOW
    status                VARCHAR(20)    NOT NULL,                   -- OPEN / IN_PROGRESS / RESOLVED
    source                VARCHAR(20)    NOT NULL,                   -- LOGISTICS / RENTER / SYSTEM
    subject               VARCHAR(150)   NOT NULL,
    description           VARCHAR(1000)  NOT NULL,
    raised_by_user_id     VARCHAR(20)    NOT NULL,
    raised_by_name        VARCHAR(120),
    assigned_to_user_id   VARCHAR(20),
    assigned_to_name      VARCHAR(120),
    resolution_notes      VARCHAR(1000),
    resolved_by           VARCHAR(20),
    resolved_at           TIMESTAMP,
    created_at            TIMESTAMP      NOT NULL,
    updated_at            TIMESTAMP      NOT NULL
);

CREATE INDEX ix_support_ticket_delivery ON support_ticket (delivery_id);
CREATE INDEX ix_support_ticket_renter ON support_ticket (renter_id);

CREATE SEQUENCE support_ticket_id_seq START WITH 1;

-- One row per run of a background job (Phase 7), so the Group Admin can see what each job did.
CREATE TABLE scheduler_run (
    run_id          VARCHAR(20)   PRIMARY KEY,                     -- RUN-000001
    job_name        VARCHAR(50)   NOT NULL,                        -- SchedulerJobName enum value
    trigger_type    VARCHAR(20)   NOT NULL,                        -- SCHEDULED / MANUAL
    started_at      TIMESTAMP     NOT NULL,
    finished_at     TIMESTAMP,
    status          VARCHAR(20)   NOT NULL,                        -- SUCCESS / FAILED
    items_checked   INT           NOT NULL DEFAULT 0,
    items_changed   INT           NOT NULL DEFAULT 0,
    summary         VARCHAR(500),                                  -- short result, or the error message
    triggered_by    VARCHAR(20)   NOT NULL                         -- admin user id, or SYSTEM-SCHEDULER
);

CREATE INDEX ix_scheduler_run_job ON scheduler_run (job_name, started_at);

CREATE SEQUENCE scheduler_run_id_seq START WITH 1;
