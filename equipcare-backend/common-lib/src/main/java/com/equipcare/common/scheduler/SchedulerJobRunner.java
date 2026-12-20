package com.equipcare.common.scheduler;

import com.equipcare.common.security.SystemTokenProvider;
import com.equipcare.common.security.SystemUserContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Phase 7: runs one background job the same way in every service:
 *   - as the system user (SystemUserContext), so calls to other services carry the system token,
 *   - with start / finish time from the shared Clock,
 *   - a failure is logged at ERROR and returned as status FAILED with the exception message
 *     (no stack trace) as the summary. It is never swallowed silently.
 *
 * Saving the result (the scheduler_run row) is done by each service, because the table lives in its schema.
 */
@Component
public class SchedulerJobRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(SchedulerJobRunner.class);

    /** scheduler_run.summary is VARCHAR(500). */
    private static final int MAX_SUMMARY_LENGTH = 500;

    private final SystemTokenProvider systemTokenProvider;
    private final Clock clock;

    public SchedulerJobRunner(SystemTokenProvider systemTokenProvider, Clock clock) {
        this.systemTokenProvider = systemTokenProvider;
        this.clock = clock;
    }

    public JobRunOutcome run(ScheduledJob job) {
        LocalDateTime startedAt = LocalDateTime.now(clock);
        try {
            JobResult result = SystemUserContext.runAsSystemUser(systemTokenProvider.getSystemUser(), job::execute);
            LOGGER.info("Job {} finished: {}", job.getJobName(), result.getSummary());
            return JobRunOutcome.builder()
                    .startedAt(startedAt)
                    .finishedAt(LocalDateTime.now(clock))
                    .status(SchedulerRunStatus.SUCCESS)
                    .itemsChecked(result.getItemsChecked())
                    .itemsChanged(result.getItemsChanged())
                    .summary(shorten(result.getSummary()))
                    .build();
        } catch (RuntimeException exception) {
            LOGGER.error("Job {} failed", job.getJobName(), exception);
            return JobRunOutcome.builder()
                    .startedAt(startedAt)
                    .finishedAt(LocalDateTime.now(clock))
                    .status(SchedulerRunStatus.FAILED)
                    .summary(shorten(failureText(exception)))
                    .build();
        }
    }

    private String failureText(RuntimeException exception) {
        if (exception.getMessage() == null || exception.getMessage().isBlank()) {
            return exception.getClass().getSimpleName();
        }
        return exception.getMessage();
    }

    private String shorten(String text) {
        if (text == null || text.length() <= MAX_SUMMARY_LENGTH) {
            return text;
        }
        return text.substring(0, MAX_SUMMARY_LENGTH);
    }
}
