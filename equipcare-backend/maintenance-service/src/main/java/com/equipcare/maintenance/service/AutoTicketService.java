package com.equipcare.maintenance.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.maintenance.constants.MaintenanceConstants;
import com.equipcare.maintenance.dto.AutoTicketItem;
import com.equipcare.maintenance.dto.AutoTicketsRequest;
import com.equipcare.maintenance.dto.AutoTicketsResponse;
import com.equipcare.maintenance.dto.SkippedAutoTicket;
import com.equipcare.maintenance.entity.MaintenanceTicket;
import com.equipcare.maintenance.enums.AlertSeverity;
import com.equipcare.maintenance.enums.AuditAction;
import com.equipcare.maintenance.enums.AutoTicketKind;
import com.equipcare.maintenance.enums.TicketSource;
import com.equipcare.maintenance.enums.TicketStatus;
import com.equipcare.maintenance.repository.MaintenanceTicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Phase 7: automatic maintenance tickets asked for by inventory-service's ASSET_SCHEDULE_CHECK job
 * (preventive maintenance due, calibration expired). Source AUTO_SCHEDULER, raised by the caller
 * (SYSTEM-SCHEDULER for the job).
 *
 * Calibration choice: Phase 4 has no separate "calibration job" queue (a calibration is only a record that a
 * technician writes), so an expired calibration becomes a normal ticket whose issue says "Calibration expired".
 * The technician records the calibration, then certifies the ticket.
 *
 * The asset's readiness is NOT changed here: an expired calibration already blocks the asset (CALIBRATION_DUE),
 * and a device that is only due for its planned service may still be in use until the technician takes it.
 *
 * Safe to repeat: an asset that already has an unfinished ticket (OPEN / IN_PROGRESS) is skipped.
 */
@Service
public class AutoTicketService {

    /** A notification names at most this many items (the rest is counted). */
    private static final int MAX_LISTED_ITEMS = 10;

    private final MaintenanceTicketRepository ticketRepository;
    private final MaintenanceTicketService ticketService;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final Clock clock;

    public AutoTicketService(MaintenanceTicketRepository ticketRepository,
                             MaintenanceTicketService ticketService,
                             AuditLogSender auditLogSender,
                             NotificationSender notificationSender,
                             Clock clock) {
        this.ticketRepository = ticketRepository;
        this.ticketService = ticketService;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.clock = clock;
    }

    @Transactional
    public AutoTicketsResponse createAutoTickets(AutoTicketsRequest request) {
        List<String> createdTicketIds = new ArrayList<>();
        List<SkippedAutoTicket> skipped = new ArrayList<>();
        for (AutoTicketItem item : request.getItems()) {
            String assetId = item.getAssetId().trim();
            MaintenanceTicket openTicket = ticketService.findOpenTicketOrNull(assetId);
            if (openTicket != null) {
                skipped.add(new SkippedAutoTicket(assetId,
                        String.format(MaintenanceConstants.AUTO_TICKET_SKIPPED_FORMAT, openTicket.getTicketId())));
                continue;
            }
            MaintenanceTicket ticket = buildTicket(item, assetId);
            // Flushed at once, so a second item for the same asset in this call sees the new ticket and is skipped.
            ticketRepository.saveAndFlush(ticket);
            createdTicketIds.add(ticket.getTicketId());
            auditLogSender.sendAudit(AuditAction.TICKET_RAISED, MaintenanceConstants.AUDIT_ENTITY_TICKET,
                    ticket.getTicketId(), "Automatic ticket " + ticket.getTicketId() + " for " + assetId + ": "
                            + ticket.getIssue());
        }
        notifyMaintenanceTeam(createdTicketIds);
        return new AutoTicketsResponse(createdTicketIds, skipped);
    }

    private MaintenanceTicket buildTicket(AutoTicketItem item, String assetId) {
        AuthenticatedUser currentUser = CurrentUserHelper.getCurrentUser();
        LocalDateTime now = LocalDateTime.now(clock);
        MaintenanceTicket ticket = new MaintenanceTicket();
        ticket.setTicketId(String.format(MaintenanceConstants.TICKET_ID_FORMAT, ticketRepository.getNextTicketNumber()));
        ticket.setAssetId(assetId);
        ticket.setHospitalId(emptyToNull(item.getHospitalId()));
        ticket.setEquipmentName(emptyToNull(item.getEquipmentName()));
        ticket.setSerialNumber(emptyToNull(item.getSerialNumber()));
        ticket.setSource(TicketSource.AUTO_SCHEDULER);
        ticket.setRaisedByUserId(currentUser.getUserId());
        ticket.setRaisedByRole(currentUser.getRoleId());
        ticket.setIssue(issueText(item));
        ticket.setDescription(emptyToNull(item.getReason()));
        ticket.setExpectedDate(item.getDueDate());
        ticket.setStatus(TicketStatus.OPEN);
        ticket.setCreatedAt(now);
        ticket.setUpdatedAt(now);
        return ticket;
    }

    private String issueText(AutoTicketItem item) {
        if (item.getJobKind() == AutoTicketKind.CALIBRATION) {
            return String.format(MaintenanceConstants.AUTO_CALIBRATION_ISSUE_FORMAT, item.getDueDate());
        }
        return String.format(MaintenanceConstants.AUTO_PREVENTIVE_ISSUE_FORMAT, item.getDueDate());
    }

    /** ONE notification per call (not one per ticket), and only when something new was created. */
    private void notifyMaintenanceTeam(List<String> createdTicketIds) {
        if (createdTicketIds.isEmpty()) {
            return;
        }
        notificationSender.sendToRoles(List.of(RoleConstants.MAINTENANCE), AlertSeverity.WARNING,
                createdTicketIds.size() + " new scheduled maintenance tickets",
                "The scheduler opened tickets for planned maintenance or expired calibration: "
                        + shortList(createdTicketIds, ", ") + ".",
                MaintenanceConstants.LINK_MAINTENANCE_QUEUE, createdTicketIds.get(0));
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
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
