package com.equipcare.logistics.entity;

import com.equipcare.common.scheduler.SchedulerRunStatus;
import com.equipcare.common.scheduler.SchedulerTriggerType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Table logistics.scheduler_run (Phase 7): one row per run of a background job, so the admin can see what it did. */
@Entity
@Table(name = "scheduler_run")
@Getter
@Setter
@NoArgsConstructor
public class SchedulerRun {

    @Id
    @Column(name = "run_id")
    private String runId;

    /** A SchedulerJobName value, for example "OVERDUE_DELIVERY_CHECK". */
    @Column(name = "job_name", nullable = false)
    private String jobName;

    @Enumerated(EnumType.STRING)
    @Column(name = "trigger_type", nullable = false)
    private SchedulerTriggerType triggerType;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "finished_at")
    private LocalDateTime finishedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private SchedulerRunStatus status;

    @Column(name = "items_checked", nullable = false)
    private int itemsChecked;

    @Column(name = "items_changed", nullable = false)
    private int itemsChanged;

    @Column(name = "summary")
    private String summary;

    /** The admin's user id for a manual run, SYSTEM-SCHEDULER for a scheduled one. */
    @Column(name = "triggered_by", nullable = false)
    private String triggeredBy;
}
