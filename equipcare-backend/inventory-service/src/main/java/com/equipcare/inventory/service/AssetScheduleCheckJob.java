package com.equipcare.inventory.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.ServiceUnavailableException;
import com.equipcare.common.scheduler.JobResult;
import com.equipcare.common.scheduler.ScheduledJob;
import com.equipcare.inventory.client.MaintenanceServiceClient;
import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.dto.AutoTicketItem;
import com.equipcare.inventory.dto.AutoTicketsRequest;
import com.equipcare.inventory.dto.AutoTicketsResult;
import com.equipcare.inventory.enums.AlertSeverity;
import com.equipcare.inventory.enums.SchedulerJobName;
import feign.FeignException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Phase 7 job ASSET_SCHEDULE_CHECK (daily):
 *   1. calibration statuses (EXPIRED / DUE_SOON) are refreshed; the Maintenance team is notified ONLY when
 *      something changed (no daily spam),
 *   2. preventive maintenance due + expired calibration are sent in ONE call to maintenance-service,
 *      which opens the tickets.
 *
 * Safe to run twice: a status that is already right is not changed again, and maintenance-service skips an
 * asset that already has an open ticket. If maintenance-service fails, the job is FAILED; the status changes
 * stay saved and the next run tries the tickets again.
 */
@Component
public class AssetScheduleCheckJob implements ScheduledJob {

    /** A notification names at most this many items (the rest is counted). */
    private static final int MAX_LISTED_ITEMS = 10;

    private final AssetScheduleService assetScheduleService;
    private final OrgLookupService orgLookupService;
    private final MaintenanceServiceClient maintenanceServiceClient;
    private final NotificationSender notificationSender;
    private final String cron;
    private final boolean enabled;

    public AssetScheduleCheckJob(AssetScheduleService assetScheduleService,
                                 OrgLookupService orgLookupService,
                                 MaintenanceServiceClient maintenanceServiceClient,
                                 NotificationSender notificationSender,
                                 @Value("${app.scheduler.asset-schedule-check.cron}") String cron,
                                 @Value("${app.scheduler.asset-schedule-check.enabled}") boolean enabled) {
        this.assetScheduleService = assetScheduleService;
        this.orgLookupService = orgLookupService;
        this.maintenanceServiceClient = maintenanceServiceClient;
        this.notificationSender = notificationSender;
        this.cron = cron;
        this.enabled = enabled;
    }

    @Override
    public String getJobName() {
        return SchedulerJobName.ASSET_SCHEDULE_CHECK.name();
    }

    @Override
    public String getJobLabel() {
        return SchedulerJobName.ASSET_SCHEDULE_CHECK.getLabel();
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
        int assetsChecked = assetScheduleService.findActiveAssets().size();
        List<String> calibrationChanges =
                assetScheduleService.refreshCalibrationStatuses(orgLookupService.getCalibrationWarningDays());
        notifyCalibrationChanges(calibrationChanges);

        List<AutoTicketItem> ticketItems = assetScheduleService.collectTicketItems();
        int ticketsCreated = requestTickets(ticketItems);

        String summary = assetsChecked + " assets checked, " + calibrationChanges.size()
                + " calibration statuses changed, " + ticketItems.size() + " due items sent, "
                + ticketsCreated + " new maintenance tickets";
        return new JobResult(assetsChecked, calibrationChanges.size() + ticketsCreated, summary);
    }

    /** Returns how many new tickets maintenance-service created. */
    private int requestTickets(List<AutoTicketItem> ticketItems) {
        if (ticketItems.isEmpty()) {
            return 0;
        }
        try {
            AutoTicketsResult result = maintenanceServiceClient.createAutoTickets(new AutoTicketsRequest(ticketItems));
            if (result == null || result.getCreatedTicketIds() == null) {
                return 0;
            }
            return result.getCreatedTicketIds().size();
        } catch (FeignException exception) {
            throw new ServiceUnavailableException(String.format(
                    InventoryConstants.MAINTENANCE_SERVICE_DOWN_FOR_TICKETS_MESSAGE, exception.getMessage()), exception);
        }
    }

    /** Maintenance is a central team: role only, no hospital. One message for all changes of this run. */
    private void notifyCalibrationChanges(List<String> calibrationChanges) {
        if (calibrationChanges.isEmpty()) {
            return;
        }
        notificationSender.sendToRoles(List.of(RoleConstants.MAINTENANCE), AlertSeverity.WARNING,
                calibrationChanges.size() + " calibration statuses changed",
                "Calibration due soon or expired: " + shortList(calibrationChanges, "; ") + ".",
                InventoryConstants.LINK_MAINTENANCE_CALIBRATION, null);
    }

    /** Lists at most MAX_LISTED_ITEMS items, so the notification stays within org-service's 1000 characters. */
    private String shortList(List<String> items, String separator) {
        if (items.size() <= MAX_LISTED_ITEMS) {
            return String.join(separator, items);
        }
        int moreCount = items.size() - MAX_LISTED_ITEMS;
        return String.join(separator, items.subList(0, MAX_LISTED_ITEMS)) + " and " + moreCount + " more";
    }
}
