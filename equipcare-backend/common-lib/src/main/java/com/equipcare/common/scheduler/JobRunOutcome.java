package com.equipcare.common.scheduler;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/** Everything a service needs to write one scheduler_run row (filled by SchedulerJobRunner). */
@Getter
@Builder
public class JobRunOutcome {

    private final LocalDateTime startedAt;
    private final LocalDateTime finishedAt;
    private final SchedulerRunStatus status;
    private final int itemsChecked;
    private final int itemsChanged;
    private final String summary;
}
