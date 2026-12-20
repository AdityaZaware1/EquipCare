package com.equipcare.inventory.enums;

/** Phase 7: the background jobs of inventory-service (stored in scheduler_run.job_name), with the text shown to the admin. */
public enum SchedulerJobName {
    ASSET_SCHEDULE_CHECK("Asset maintenance & calibration check");

    private final String label;

    SchedulerJobName(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
