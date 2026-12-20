package com.equipcare.rental.service;

import com.equipcare.common.scheduler.JobResult;
import com.equipcare.common.scheduler.ScheduledJob;
import com.equipcare.rental.entity.Rental;
import com.equipcare.rental.enums.OverdueRentalOutcome;
import com.equipcare.rental.enums.RentalStatus;
import com.equipcare.rental.enums.SchedulerJobName;
import com.equipcare.rental.repository.RentalRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Phase 7 job RENTAL_DUE_CHECK (daily):
 *   - reminder: ACTIVE rentals ending within the next app.rental.due-reminder-days days, not reminded yet;
 *   - auto-return: ACTIVE rentals whose end date + app.rental.auto-return-grace-days is before today
 *     (see RentalDueProcessor; an ACTIVE rental never has an unfinished return, because starting a return
 *     moves it to RETURN_REQUESTED).
 *
 * Each rental runs in its own transaction. When some rentals fail (for example logistics-service is down),
 * the others are still done, and the run ends FAILED with the counts and the first error.
 */
@Component
public class RentalDueCheckJob implements ScheduledJob {

    private static final Logger LOGGER = LoggerFactory.getLogger(RentalDueCheckJob.class);

    private final RentalRepository rentalRepository;
    private final RentalDueProcessor dueProcessor;
    private final Clock clock;
    private final int dueReminderDays;
    private final int autoReturnGraceDays;
    private final String cron;
    private final boolean enabled;

    public RentalDueCheckJob(RentalRepository rentalRepository,
                             RentalDueProcessor dueProcessor,
                             Clock clock,
                             @Value("${app.rental.due-reminder-days}") int dueReminderDays,
                             @Value("${app.rental.auto-return-grace-days}") int autoReturnGraceDays,
                             @Value("${app.scheduler.rental-due-check.cron}") String cron,
                             @Value("${app.scheduler.rental-due-check.enabled}") boolean enabled) {
        this.rentalRepository = rentalRepository;
        this.dueProcessor = dueProcessor;
        this.clock = clock;
        this.dueReminderDays = dueReminderDays;
        this.autoReturnGraceDays = autoReturnGraceDays;
        this.cron = cron;
        this.enabled = enabled;
    }

    @Override
    public String getJobName() {
        return SchedulerJobName.RENTAL_DUE_CHECK.name();
    }

    @Override
    public String getJobLabel() {
        return SchedulerJobName.RENTAL_DUE_CHECK.getLabel();
    }

    @Override
    public String getCron() {
        return cron;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public JobResult execute() {
        LocalDate today = LocalDate.now(clock);
        List<Rental> reminderRentals = rentalRepository.findByStatusAndEndDateBetweenAndDueReminderSentAtIsNullOrderByRentalIdAsc(
                RentalStatus.ACTIVE, today, today.plusDays(dueReminderDays));
        List<Rental> overdueRentals = rentalRepository.findByStatusAndEndDateBeforeOrderByRentalIdAsc(
                RentalStatus.ACTIVE, today.minusDays(autoReturnGraceDays));

        int remindersSent = 0;
        for (Rental rental : reminderRentals) {
            if (dueProcessor.sendDueReminder(rental.getRentalId())) {
                remindersSent++;
            }
        }

        int returnsStarted = 0;
        int extensionAlerts = 0;
        int failures = 0;
        String firstError = null;
        for (Rental rental : overdueRentals) {
            try {
                OverdueRentalOutcome outcome = dueProcessor.handleOverdueRental(rental.getRentalId());
                if (outcome == OverdueRentalOutcome.RETURN_STARTED) {
                    returnsStarted++;
                } else if (outcome == OverdueRentalOutcome.EXTENSION_ALERT_SENT) {
                    extensionAlerts++;
                }
            } catch (RuntimeException exception) {
                // Logged and counted; the run is reported as FAILED below (never swallowed silently).
                LOGGER.error("Automatic return of rental {} failed", rental.getRentalId(), exception);
                failures++;
                if (firstError == null) {
                    firstError = rental.getRentalId() + ": " + exception.getMessage();
                }
            }
        }

        String summary = remindersSent + " reminders sent, " + returnsStarted + " automatic returns started, "
                + extensionAlerts + " extension alerts sent";
        if (failures > 0) {
            throw new IllegalStateException(summary + "; " + failures + " rentals failed (" + firstError + ")");
        }
        int itemsChecked = reminderRentals.size() + overdueRentals.size();
        return new JobResult(itemsChecked, remindersSent + returnsStarted + extensionAlerts, summary);
    }
}
