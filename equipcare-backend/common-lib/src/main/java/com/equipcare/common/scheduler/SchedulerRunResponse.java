package com.equipcare.common.scheduler;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** One run of a background job, as sent to React (GET /scheduler/runs, POST /scheduler/run). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SchedulerRunResponse {

    private String runId;
    private String jobName;
    private String jobLabel;
    private SchedulerTriggerType triggerType;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private SchedulerRunStatus status;
    private int itemsChecked;
    private int itemsChanged;
    private String summary;
    private String triggeredBy;
}
