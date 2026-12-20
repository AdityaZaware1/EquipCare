package com.equipcare.inventory.mapper;

import com.equipcare.common.scheduler.SchedulerRunResponse;
import com.equipcare.inventory.entity.SchedulerRun;

/** scheduler_run row -> SchedulerRunResponse. */
public final class SchedulerRunMapper {

    private SchedulerRunMapper() {
    }

    public static SchedulerRunResponse toResponse(SchedulerRun run, String jobLabel) {
        return SchedulerRunResponse.builder()
                .runId(run.getRunId())
                .jobName(run.getJobName())
                .jobLabel(jobLabel)
                .triggerType(run.getTriggerType())
                .startedAt(run.getStartedAt())
                .finishedAt(run.getFinishedAt())
                .status(run.getStatus())
                .itemsChecked(run.getItemsChecked())
                .itemsChanged(run.getItemsChanged())
                .summary(run.getSummary())
                .triggeredBy(run.getTriggeredBy())
                .build();
    }
}
