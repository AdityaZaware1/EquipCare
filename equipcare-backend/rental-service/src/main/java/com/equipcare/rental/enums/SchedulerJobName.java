package com.equipcare.rental.enums;

/** Phase 7: the background jobs of rental-service (stored in scheduler_run.job_name), with the text shown to the admin. */
public enum SchedulerJobName {
    RENTAL_DUE_CHECK("Rental due-date check");

    private final String label;

    SchedulerJobName(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
