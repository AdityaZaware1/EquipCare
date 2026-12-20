package com.equipcare.common.scheduler;

/**
 * Phase 7: one background job of a service (for example RENTAL_DUE_CHECK).
 *
 * Each job is a Spring bean that implements this interface. The service's SchedulerRunService finds all
 * of them, runs them on their cron schedule or by hand, and writes one scheduler_run row per run.
 *
 * Rule for every job: it must be safe to run twice (it never creates a second ticket, reminder or return
 * for the same thing), and it reads "today" from the shared Clock bean.
 */
public interface ScheduledJob {

    /** The enum value stored in scheduler_run.job_name, for example "RENTAL_DUE_CHECK". */
    String getJobName();

    /** Text for the admin dashboard, for example "Rental due-date check". */
    String getJobLabel();

    /** The cron expression from application.yml (shown on the admin dashboard). */
    String getCron();

    /** False = the scheduled runs are skipped (a manual run still works). From application.yml. */
    boolean isEnabled();

    /** Does the work. Runs as the system user. Throws an exception when the job failed. */
    JobResult execute();
}
