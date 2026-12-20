package com.equipcare.logistics.enums;

/** Phase 7: the background jobs of logistics-service (stored in scheduler_run.job_name), with the text shown to the admin. */
public enum SchedulerJobName {
    OVERDUE_DELIVERY_CHECK("Overdue delivery check");

    private final String label;

    SchedulerJobName(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
