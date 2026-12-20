package com.equipcare.inventory.config;

import com.equipcare.inventory.enums.SchedulerJobName;
import com.equipcare.inventory.service.SchedulerRunService;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Phase 7: turns on Spring's scheduler and starts each background job on its cron schedule
 * (app.scheduler.<job>.cron in application.yml, in the app.time-zone time zone).
 * The job itself and its "enabled" check live in SchedulerRunService and the job class.
 */
@Configuration
@EnableScheduling
public class ScheduledJobTrigger {

    private final SchedulerRunService schedulerRunService;

    public ScheduledJobTrigger(SchedulerRunService schedulerRunService) {
        this.schedulerRunService = schedulerRunService;
    }

    @Scheduled(cron = "${app.scheduler.asset-schedule-check.cron}", zone = "${app.time-zone}")
    public void runAssetScheduleCheck() {
        schedulerRunService.runScheduled(SchedulerJobName.ASSET_SCHEDULE_CHECK.name());
    }
}
