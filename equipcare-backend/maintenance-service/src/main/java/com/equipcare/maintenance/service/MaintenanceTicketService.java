package com.equipcare.maintenance.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ForbiddenException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.maintenance.constants.MaintenanceConstants;
import com.equipcare.maintenance.dto.AssetSummary;
import com.equipcare.maintenance.dto.CreateTicketRequest;
import com.equipcare.maintenance.dto.ReadinessUpdateRequest;
import com.equipcare.maintenance.dto.RentalPoolAssetSummary;
import com.equipcare.maintenance.dto.RentalSummary;
import com.equipcare.maintenance.dto.TicketFeedbackRequest;
import com.equipcare.maintenance.dto.TicketResponse;
import com.equipcare.maintenance.entity.MaintenanceTicket;
import com.equipcare.maintenance.enums.AlertSeverity;
import com.equipcare.maintenance.enums.AuditAction;
import com.equipcare.maintenance.enums.ReadinessCheckType;
import com.equipcare.maintenance.enums.TicketSource;
import com.equipcare.maintenance.enums.TicketStatus;
import com.equipcare.maintenance.mapper.TicketMapper;
import com.equipcare.maintenance.repository.MaintenanceTicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Maintenance tickets: list, raise (Hospital Manager), assign (Maintenance) and feedback.
 * Certification lives in TicketCertificationService.
 */
@Service
public class MaintenanceTicketService {

    /** A ticket in one of these statuses is still being worked on. */
    private static final List<TicketStatus> UNFINISHED_STATUSES = List.of(TicketStatus.OPEN, TicketStatus.IN_PROGRESS);

    private final MaintenanceTicketRepository ticketRepository;
    private final InventoryGateway inventoryGateway;
    private final HospitalAccessGuard hospitalAccessGuard;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final RenterRentalChecker renterRentalChecker;
    private final Clock clock;

    public MaintenanceTicketService(MaintenanceTicketRepository ticketRepository,
                                    InventoryGateway inventoryGateway,
                                    HospitalAccessGuard hospitalAccessGuard,
                                    AuditLogSender auditLogSender,
                                    NotificationSender notificationSender,
                                    RenterRentalChecker renterRentalChecker,
                                    Clock clock) {
        this.ticketRepository = ticketRepository;
        this.inventoryGateway = inventoryGateway;
        this.hospitalAccessGuard = hospitalAccessGuard;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.renterRentalChecker = renterRentalChecker;
        this.clock = clock;
    }

    /** Newest first. Hospital Managers see their hospital, renters their own tickets, the rest everything. */
    @Transactional(readOnly = true)
    public List<TicketResponse> listTickets(TicketStatus status, String assetId) {
        List<TicketResponse> ticketResponses = new ArrayList<>();
        for (MaintenanceTicket ticket : ticketRepository.findAllByOrderByCreatedAtDescTicketIdDesc()) {
            if (matchesFilter(ticket, status, assetId) && canSee(ticket)) {
                ticketResponses.add(TicketMapper.toResponse(ticket));
            }
        }
        return ticketResponses;
    }

    /**
     * Hospital Manager raises a ticket for an asset of their own hospital. The asset is marked
     * "maintenance REQUIRED" in inventory-service, so it is blocked until the ticket is certified.
     */
    @Transactional
    public TicketResponse createTicket(CreateTicketRequest request) {
        checkExpectedDateNotInPast(request.getExpectedDate());
        if (hospitalAccessGuard.isExternalRenter()) {
            return createRenterTicket(request);
        }
        AssetSummary asset = inventoryGateway.getWorkableAsset(request.getAssetId());
        hospitalAccessGuard.checkOwnHospital(asset.getCurrentHospitalId());
        checkNoOpenTicket(asset.getAssetId());

        MaintenanceTicket ticket = buildTicket(request, asset);
        ticketRepository.saveAndFlush(ticket);

        inventoryGateway.updateReadiness(asset.getAssetId(), ReadinessUpdateRequest.builder()
                .checkType(ReadinessCheckType.MAINTENANCE)
                .maintenanceStatus(MaintenanceConstants.MAINTENANCE_STATUS_REQUIRED)
                .referenceId(ticket.getTicketId())
                .notes("Maintenance ticket: " + ticket.getIssue())
                .build());

        sendTicketRaisedMessages(ticket, ticket.getHospitalId());
        return TicketMapper.toResponse(ticket);
    }

    /**
     * Phase 6: a renter reports a problem with a device of their own ACTIVE rental. The device is RENTED, so
     * its readiness is NOT changed here (the renter may not do that); it is checked anyway when it comes back.
     */
    private TicketResponse createRenterTicket(CreateTicketRequest request) {
        RentalSummary rental = renterRentalChecker.findOwnActiveRental(request.getAssetId(), request.getRentalId());
        RentalPoolAssetSummary poolAsset = inventoryGateway.getRentalPoolAsset(request.getAssetId());
        checkNoOpenTicket(poolAsset.getAssetId());
        AssetSummary asset = AssetSummary.builder()
                .assetId(poolAsset.getAssetId())
                .equipmentName(poolAsset.getModelName())
                .serialNumber(poolAsset.getSerialNumber())
                .currentHospitalId(poolAsset.getHospitalId())
                .build();

        MaintenanceTicket ticket = buildTicket(request, asset);
        ticket.setSource(TicketSource.RENTER);
        ticket.setRentalId(rental.getRentalId());
        ticketRepository.save(ticket);
        sendTicketRaisedMessages(ticket, "Renter " + ticket.getRaisedByUserId() + " (rental " + rental.getRentalId() + ")");
        return TicketMapper.toResponse(ticket);
    }

    /** Maintenance is a central team: the notification goes to the role only, never to a hospital. */
    private void sendTicketRaisedMessages(MaintenanceTicket ticket, String raisedByText) {
        auditLogSender.sendAudit(AuditAction.TICKET_RAISED, MaintenanceConstants.AUDIT_ENTITY_TICKET,
                ticket.getTicketId(), raisedByText + " raised " + ticket.getTicketId()
                        + " for " + ticket.getAssetId() + ": " + ticket.getIssue());
        notificationSender.sendToRoles(List.of(RoleConstants.MAINTENANCE), AlertSeverity.WARNING,
                "New maintenance ticket (" + ticket.getTicketId() + ")",
                raisedByText + " reported a problem with " + ticket.getAssetId() + " ("
                        + ticket.getEquipmentName() + "): " + ticket.getIssue(),
                MaintenanceConstants.LINK_MAINTENANCE_QUEUE, ticket.getTicketId());
    }

    /** The maintenance user takes the ticket: OPEN -> IN_PROGRESS, assigned to the caller. */
    @Transactional
    public TicketResponse assignToMe(String ticketId) {
        MaintenanceTicket ticket = findTicket(ticketId);
        if (ticket.getStatus() != TicketStatus.OPEN) {
            throw new BusinessException("Only an OPEN ticket can be assigned (ticket " + ticketId + " is "
                    + ticket.getStatus() + ")");
        }
        String technicianId = CurrentUserHelper.getCurrentUser().getUserId();
        ticket.setStatus(TicketStatus.IN_PROGRESS);
        ticket.setAssignedTechnicianId(technicianId);
        ticket.setUpdatedAt(LocalDateTime.now(clock));
        ticketRepository.save(ticket);

        auditLogSender.sendAudit(AuditAction.TICKET_ASSIGNED, MaintenanceConstants.AUDIT_ENTITY_TICKET,
                ticketId, technicianId + " took " + ticketId + " (" + ticket.getAssetId() + ")");
        return TicketMapper.toResponse(ticket);
    }

    /** Only the person who raised a COMPLETED ticket may rate it. */
    @Transactional
    public TicketResponse giveFeedback(String ticketId, TicketFeedbackRequest request) {
        MaintenanceTicket ticket = findTicket(ticketId);
        String userId = CurrentUserHelper.getCurrentUser().getUserId();
        if (!Objects.equals(userId, ticket.getRaisedByUserId())) {
            throw new ForbiddenException(MaintenanceConstants.NOT_TICKET_OWNER_MESSAGE);
        }
        if (ticket.getStatus() != TicketStatus.COMPLETED) {
            throw new BusinessException("Feedback can only be given after the ticket is completed");
        }
        ticket.setRating(request.getRating());
        ticket.setFeedback(emptyToNull(request.getFeedback()));
        ticket.setUpdatedAt(LocalDateTime.now(clock));
        ticketRepository.save(ticket);

        auditLogSender.sendAudit(AuditAction.TICKET_FEEDBACK, MaintenanceConstants.AUDIT_ENTITY_TICKET,
                ticketId, userId + " rated " + ticketId + " " + request.getRating() + "/5");
        return TicketMapper.toResponse(ticket);
    }

    /** Used when a maintenance record names a ticket: it must exist, be unfinished and belong to that asset. */
    public MaintenanceTicket checkTicketIsOpenForAsset(String ticketId, String assetId) {
        MaintenanceTicket ticket = findTicket(ticketId);
        if (!ticket.getAssetId().equals(assetId)) {
            throw new BusinessException("Ticket " + ticketId + " belongs to asset " + ticket.getAssetId());
        }
        if (!UNFINISHED_STATUSES.contains(ticket.getStatus())) {
            throw new BusinessException("Ticket " + ticketId + " is already " + ticket.getStatus());
        }
        return ticket;
    }

    /** A CLEARED maintenance job on a ticket moves it to IN_PROGRESS (certification closes it). */
    public void moveToInProgress(String ticketId, String technicianId) {
        MaintenanceTicket ticket = findTicket(ticketId);
        ticket.setStatus(TicketStatus.IN_PROGRESS);
        if (ticket.getAssignedTechnicianId() == null) {
            ticket.setAssignedTechnicianId(technicianId);
        }
        ticket.setUpdatedAt(LocalDateTime.now(clock));
        ticketRepository.save(ticket);
    }

    public MaintenanceTicket findTicket(String ticketId) {
        return ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Maintenance ticket", ticketId));
    }

    /** Phase 6: the unfinished ticket of an asset, or null (post-return checks reuse it). */
    public MaintenanceTicket findOpenTicketOrNull(String assetId) {
        List<MaintenanceTicket> openTickets = ticketRepository.findByAssetIdAndStatusIn(assetId, UNFINISHED_STATUSES);
        if (openTickets.isEmpty()) {
            return null;
        }
        return openTickets.get(0);
    }

    private void checkNoOpenTicket(String assetId) {
        List<MaintenanceTicket> openTickets = ticketRepository.findByAssetIdAndStatusIn(assetId, UNFINISHED_STATUSES);
        if (!openTickets.isEmpty()) {
            throw new BusinessException("Asset " + assetId + " already has an open maintenance ticket ("
                    + openTickets.get(0).getTicketId() + ")");
        }
    }

    /** Phase 8: the date the problem should be fixed by is optional, but it cannot be a day that is already over. */
    private void checkExpectedDateNotInPast(LocalDate expectedDate) {
        if (expectedDate != null && expectedDate.isBefore(LocalDate.now(clock))) {
            throw new BusinessException(MaintenanceConstants.EXPECTED_DATE_IN_PAST_MESSAGE);
        }
    }

    private MaintenanceTicket buildTicket(CreateTicketRequest request, AssetSummary asset) {
        AuthenticatedUser currentUser = CurrentUserHelper.getCurrentUser();
        LocalDateTime now = LocalDateTime.now(clock);

        MaintenanceTicket ticket = new MaintenanceTicket();
        ticket.setTicketId(String.format(MaintenanceConstants.TICKET_ID_FORMAT, ticketRepository.getNextTicketNumber()));
        ticket.setAssetId(asset.getAssetId());
        ticket.setHospitalId(asset.getCurrentHospitalId());
        ticket.setEquipmentName(asset.getEquipmentName());
        ticket.setSerialNumber(asset.getSerialNumber());
        ticket.setSource(TicketSource.HOSPITAL_MANAGER);
        ticket.setRaisedByUserId(currentUser.getUserId());
        ticket.setRaisedByRole(currentUser.getRoleId());
        ticket.setContactPhone(emptyToNull(request.getContactPhone()));
        ticket.setIssue(request.getIssue().trim());
        ticket.setDescription(emptyToNull(request.getDescription()));
        ticket.setExpectedDate(request.getExpectedDate());
        ticket.setStatus(TicketStatus.OPEN);
        ticket.setCreatedAt(now);
        ticket.setUpdatedAt(now);
        return ticket;
    }

    private boolean matchesFilter(MaintenanceTicket ticket, TicketStatus status, String assetId) {
        if (status != null && ticket.getStatus() != status) {
            return false;
        }
        String cleanAssetId = emptyToNull(assetId);
        return cleanAssetId == null || cleanAssetId.equals(ticket.getAssetId());
    }

    private boolean canSee(MaintenanceTicket ticket) {
        if (hospitalAccessGuard.isExternalRenter()) {
            return Objects.equals(CurrentUserHelper.getCurrentUser().getUserId(), ticket.getRaisedByUserId());
        }
        return hospitalAccessGuard.canSeeHospital(ticket.getHospitalId());
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
