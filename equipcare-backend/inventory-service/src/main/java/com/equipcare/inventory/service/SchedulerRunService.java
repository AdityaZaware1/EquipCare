package com.equipcare.inventory.service;

import com.equipcare.common.constants.SecurityConstants;
import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.scheduler.JobRunOutcome;
import com.equipcare.common.scheduler.ScheduledJob;
import com.equipcare.common.scheduler.SchedulerJobResponse;
import com.equipcare.common.scheduler.SchedulerJobRunner;
import com.equipcare.common.scheduler.SchedulerRunResponse;
import com.equipcare.common.scheduler.SchedulerTriggerType;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.entity.SchedulerRun;
import com.equipcare.inventory.mapper.SchedulerRunMapper;
import com.equipcare.inventory.repository.SchedulerRunRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Phase 7: starts the background jobs of this service (by the clock or by the Group Admin's "Run now")
 * and writes one scheduler_run row per run.
 *
 * Not @Transactional itself: each job decides its own transactions, and the run row must be saved
 * even when the job failed.
 */
@Service
public class SchedulerRunService {

    private static final Logger LOGGER = LoggerFactory.getLogger(SchedulerRunService.class);

    private final SchedulerRunRepository runRepository;
    private final SchedulerJobRunner jobRunner;
    private final List<ScheduledJob> jobs;
    private final int maxRunLimit;

    public SchedulerRunService(SchedulerRunRepository runRepository,
                               SchedulerJobRunner jobRunner,
                               List<ScheduledJob> jobs,
                               @Value("${app.scheduler.max-run-limit}") int maxRunLimit) {
        this.runRepository = runRepository;
        this.jobRunner = jobRunner;
        this.jobs = jobs;
        this.maxRunLimit = maxRunLimit;
    }

    /** Called by ScheduledJobTrigger on the cron schedule. A disabled job is skipped (no row written). */
    public void runScheduled(String jobName) {
        ScheduledJob job = findJob(jobName);
        if (!job.isEnabled()) {
            LOGGER.debug("Job {} is disabled in application.yml; scheduled run skipped", jobName);
            return;
        }
        runAndRecord(job, SchedulerTriggerType.SCHEDULED, SecurityConstants.SYSTEM_USER_ID);
    }

    /** "Run now" by the Group Admin. Works even when the job is disabled for scheduled runs. 400 for an unknown job. */
    public SchedulerRunResponse runManually(String jobName) {
        String adminUserId = CurrentUserHelper.getCurrentUser().getUserId();
        return runAndRecord(findJob(jobName), SchedulerTriggerType.MANUAL, adminUserId);
    }

    /** The newest runs first. The limit is kept between 1 and app.scheduler.max-run-limit. */
    @Transactional(readOnly = true)
    public List<SchedulerRunResponse> listRuns(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, maxRunLimit));
        List<SchedulerRunResponse> responses = new ArrayList<>();
        for (SchedulerRun run : runRepository.findAllByOrderByStartedAtDescRunIdDesc(PageRequest.of(0, safeLimit))) {
            responses.add(SchedulerRunMapper.toResponse(run, labelOf(run.getJobName())));
        }
        return responses;
    }

    /** Every job of this service with its schedule and its last run. */
    @Transactional(readOnly = true)
    public List<SchedulerJobResponse> listJobs() {
        List<SchedulerJobResponse> responses = new ArrayList<>();
        for (ScheduledJob job : jobs) {
            SchedulerRunResponse lastRun = runRepository.findFirstByJobNameOrderByStartedAtDescRunIdDesc(job.getJobName())
                    .map(run -> SchedulerRunMapper.toResponse(run, job.getJobLabel()))
                    .orElse(null);
            responses.add(SchedulerJobResponse.builder()
                    .jobName(job.getJobName())
                    .label(job.getJobLabel())
                    .cron(job.getCron())
                    .enabled(job.isEnabled())
                    .lastRun(lastRun)
                    .build());
        }
        return responses;
    }

    private SchedulerRunResponse runAndRecord(ScheduledJob job, SchedulerTriggerType triggerType, String triggeredBy) {
        JobRunOutcome outcome = jobRunner.run(job);

        SchedulerRun run = new SchedulerRun();
        run.setRunId(String.format(InventoryConstants.SCHEDULER_RUN_ID_FORMAT, runRepository.getNextRunNumber()));
        run.setJobName(job.getJobName());
        run.setTriggerType(triggerType);
        run.setStartedAt(outcome.getStartedAt());
        run.setFinishedAt(outcome.getFinishedAt());
        run.setStatus(outcome.getStatus());
        run.setItemsChecked(outcome.getItemsChecked());
        run.setItemsChanged(outcome.getItemsChanged());
        run.setSummary(outcome.getSummary());
        run.setTriggeredBy(triggeredBy);
        runRepository.save(run);
        return SchedulerRunMapper.toResponse(run, job.getJobLabel());
    }

    private ScheduledJob findJob(String jobName) {
        for (ScheduledJob job : jobs) {
            if (job.getJobName().equals(jobName)) {
                return job;
            }
        }
        throw new BusinessException(String.format(InventoryConstants.UNKNOWN_JOB_MESSAGE, jobName));
    }

    /** The label of a job name stored in an old row; the name itself if the job no longer exists. */
    private String labelOf(String jobName) {
        for (ScheduledJob job : jobs) {
            if (job.getJobName().equals(jobName)) {
                return job.getJobLabel();
            }
        }
        return jobName;
    }
}
