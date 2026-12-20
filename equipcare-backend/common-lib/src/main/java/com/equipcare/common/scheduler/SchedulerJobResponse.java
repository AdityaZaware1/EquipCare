package com.equipcare.common.scheduler;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One background job for the admin dashboard (GET /scheduler/jobs). lastRun is null before the first run. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SchedulerJobResponse {

    private String jobName;
    private String label;
    private String cron;
    private boolean enabled;
    private SchedulerRunResponse lastRun;
}
