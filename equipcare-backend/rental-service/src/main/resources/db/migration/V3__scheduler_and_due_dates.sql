-- =====================================================================
-- rental-service: V3 - Phase 7 (background job RENTAL_DUE_CHECK).
-- Never edit older files. This file only ADDS things.
-- =====================================================================

-- When the "your rental ends soon" reminder was sent (NULL = not yet). Cleared again when an extension
-- is approved, so the renter is reminded about the NEW end date too. Makes the job safe to run twice.
ALTER TABLE rental ADD COLUMN due_reminder_sent_at TIMESTAMP;

-- When the owning Hospital Manager was told "this overdue rental waits for your extension decision"
-- (sent only once per rental).
ALTER TABLE rental ADD COLUMN overdue_alert_sent_at TIMESTAMP;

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
