package com.equipcare.common.scheduler;

/** How a background job was started: by its cron schedule, or by hand ("Run now" of the Group Admin). */
public enum SchedulerTriggerType {
    SCHEDULED,
    MANUAL
}
