package com.equipcare.maintenance.service;

import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.maintenance.constants.MaintenanceConstants;
import com.equipcare.maintenance.dto.AssetSummary;
import com.equipcare.maintenance.dto.PostReturnRequest;
import com.equipcare.maintenance.dto.PostReturnResponse;
import com.equipcare.maintenance.entity.MaintenanceTicket;
import com.equipcare.maintenance.entity.SanitizationRequest;
import com.equipcare.maintenance.enums.AuditAction;
import com.equipcare.maintenance.enums.TicketSource;
import com.equipcare.maintenance.enums.TicketStatus;
import com.equipcare.maintenance.repository.MaintenanceTicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Phase 6: when a Hospital Manager confirms a returned rental, rental-service asks us for the two checks
 * every returned device needs: a POST_RETURN maintenance ticket and a POST_RETURN sanitization request
 * (one transaction: both or none).
 *
 * Safe to repeat (rental-service retries when a later step failed): an unfinished ticket / PENDING request
 * of the asset is reused, for example a ticket the renter raised during the rental.
 * No notifications here: rental-service notifies the maintenance and sanitization teams.
 * No readiness change here: inventory-service's MARK_RETURNED sets maintenance REQUIRED and sanitization PENDING.
 */
@Service
public class PostReturnService {

    private final MaintenanceTicketRepository ticketRepository;
    private final MaintenanceTicketService ticketService;
    private final SanitizationRequestService sanitizationRequestService;
    private final InventoryGateway inventoryGateway;
    private final HospitalAccessGuard hospitalAccessGuard;
    private final AuditLogSender auditLogSender;
    private final Clock clock;

    public PostReturnService(MaintenanceTicketRepository ticketRepository,
                             MaintenanceTicketService ticketService,
                             SanitizationRequestService sanitizationRequestService,
                             InventoryGateway inventoryGateway,
                             HospitalAccessGuard hospitalAccessGuard,
                             AuditLogSender auditLogSender,
                             Clock clock) {
        this.ticketRepository = ticketRepository;
        this.ticketService = ticketService;
        this.sanitizationRequestService = sanitizationRequestService;
        this.inventoryGateway = inventoryGateway;
        this.hospitalAccessGuard = hospitalAccessGuard;
        this.auditLogSender = auditLogSender;
        this.clock = clock;
    }

    @Transactional
    public PostReturnResponse createPostReturnChecks(PostReturnRequest request) {
        hospitalAccessGuard.checkOwnHospital(request.getHospitalId());
        // getAsset, not getWorkableAsset: the device is still IN_TRANSIT until inventory's MARK_RETURNED.
        AssetSummary asset = inventoryGateway.getAsset(request.getAssetId());
        hospitalAccessGuard.checkOwnHospital(asset.getCurrentHospitalId());

        MaintenanceTicket ticket = findOrCreateTicket(asset, request);
        String reason = String.format(MaintenanceConstants.POST_RETURN_REASON_FORMAT, request.getRentalId(),
                request.getCondition());
        SanitizationRequest sanitizationRequest =
                sanitizationRequestService.findOrCreatePostReturnRequest(asset, request.getRentalId(), reason);
        return new PostReturnResponse(ticket.getTicketId(), sanitizationRequest.getRequestId());
    }

    private MaintenanceTicket findOrCreateTicket(AssetSummary asset, PostReturnRequest request) {
        MaintenanceTicket openTicket = ticketService.findOpenTicketOrNull(asset.getAssetId());
        if (openTicket != null) {
            return openTicket;
        }
        AuthenticatedUser currentUser = CurrentUserHelper.getCurrentUser();
        LocalDateTime now = LocalDateTime.now(clock);
        MaintenanceTicket ticket = new MaintenanceTicket();
        ticket.setTicketId(String.format(MaintenanceConstants.TICKET_ID_FORMAT, ticketRepository.getNextTicketNumber()));
        ticket.setAssetId(asset.getAssetId());
        ticket.setHospitalId(asset.getCurrentHospitalId());
        ticket.setEquipmentName(asset.getEquipmentName());
        ticket.setSerialNumber(asset.getSerialNumber());
        ticket.setSource(TicketSource.POST_RETURN);
        ticket.setRentalId(request.getRentalId());
        ticket.setRaisedByUserId(currentUser.getUserId());
        ticket.setRaisedByRole(currentUser.getRoleId());
        ticket.setIssue(String.format(MaintenanceConstants.POST_RETURN_ISSUE_FORMAT, request.getRentalId()));
        ticket.setDescription(buildDescription(request));
        ticket.setStatus(TicketStatus.OPEN);
        ticket.setCreatedAt(now);
        ticket.setUpdatedAt(now);
        ticketRepository.save(ticket);

        auditLogSender.sendAudit(AuditAction.TICKET_RAISED, MaintenanceConstants.AUDIT_ENTITY_TICKET,
                ticket.getTicketId(), "Post-return ticket " + ticket.getTicketId() + " for " + ticket.getAssetId()
                        + " (rental " + request.getRentalId() + ")");
        return ticket;
    }

    private String buildDescription(PostReturnRequest request) {
        String description = "Condition on receipt: " + request.getCondition();
        if (request.getNotes() != null && !request.getNotes().isBlank()) {
            description = description + ". " + request.getNotes().trim();
        }
        return description;
    }
}
