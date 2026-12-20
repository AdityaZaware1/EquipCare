package com.equipcare.logistics.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ForbiddenException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.logistics.constants.LogisticsConstants;
import com.equipcare.logistics.dto.CreateSupportTicketRequest;
import com.equipcare.logistics.dto.ResolveSupportTicketRequest;
import com.equipcare.logistics.dto.SupportTicketResponse;
import com.equipcare.logistics.dto.SupportTicketSummaryResponse;
import com.equipcare.logistics.entity.SupportTicket;
import com.equipcare.logistics.enums.AlertSeverity;
import com.equipcare.logistics.enums.AuditAction;
import com.equipcare.logistics.enums.SupportCategory;
import com.equipcare.logistics.enums.SupportPriority;
import com.equipcare.logistics.enums.SupportStatus;
import com.equipcare.logistics.mapper.SupportTicketMapper;
import com.equipcare.logistics.repository.SupportTicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Phase 7: support tickets: lists, summary, start and resolve. Creating lives in SupportTicketCreator.
 *   - Logistics and Group Admin see every ticket.
 *   - A renter sees only the tickets about their own deliveries and rentals (renter_id = the renter).
 *   - Only Logistics starts and resolves tickets.
 */
@Service
public class SupportTicketService {

    /** Tickets that still need work. */
    private static final List<SupportStatus> UNRESOLVED_STATUSES = List.of(SupportStatus.OPEN, SupportStatus.IN_PROGRESS);

    private final SupportTicketRepository ticketRepository;
    private final SupportTicketCreator ticketCreator;
    private final LogisticsAccessGuard accessGuard;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final Clock clock;

    public SupportTicketService(SupportTicketRepository ticketRepository,
                                SupportTicketCreator ticketCreator,
                                LogisticsAccessGuard accessGuard,
                                AuditLogSender auditLogSender,
                                NotificationSender notificationSender,
                                Clock clock) {
        this.ticketRepository = ticketRepository;
        this.ticketCreator = ticketCreator;
        this.accessGuard = accessGuard;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.clock = clock;
    }

    /** Newest first. Every filter is optional. */
    @Transactional(readOnly = true)
    public List<SupportTicketResponse> listTickets(SupportStatus status, SupportPriority priority,
                                                   SupportCategory category, String rentalId) {
        List<SupportTicketResponse> responses = new ArrayList<>();
        for (SupportTicket ticket : loadVisibleTickets()) {
            if (matchesFilters(ticket, status, priority, category, rentalId)) {
                responses.add(toResponse(ticket));
            }
        }
        return responses;
    }

    /** 404 when it does not exist, 403 when a renter asks for another renter's ticket. */
    @Transactional(readOnly = true)
    public SupportTicketResponse getTicket(String ticketId) {
        SupportTicket ticket = findTicket(ticketId);
        checkCanSee(ticket);
        return toResponse(ticket);
    }

    @Transactional(readOnly = true)
    public SupportTicketSummaryResponse getSummary() {
        return SupportTicketSummaryResponse.builder()
                .open(ticketRepository.countByStatus(SupportStatus.OPEN))
                .inProgress(ticketRepository.countByStatus(SupportStatus.IN_PROGRESS))
                .resolved(ticketRepository.countByStatus(SupportStatus.RESOLVED))
                .urgentOpen(ticketRepository.countByPriorityAndStatusIn(SupportPriority.URGENT, UNRESOLVED_STATUSES))
                .build();
    }

    @Transactional
    public SupportTicketResponse createTicket(CreateSupportTicketRequest request) {
        return toResponse(ticketCreator.createByUser(request));
    }

    /** OPEN -> IN_PROGRESS, assigned to the logistics user who presses "Start". */
    @Transactional
    public SupportTicketResponse startTicket(String ticketId) {
        SupportTicket ticket = findTicketForUpdate(ticketId);
        if (ticket.getStatus() != SupportStatus.OPEN) {
            throw new BusinessException(String.format(LogisticsConstants.SUPPORT_TICKET_NOT_OPEN_MESSAGE,
                    ticketId, ticket.getStatus().getLabel()));
        }
        AuthenticatedUser currentUser = accessGuard.currentUser();
        ticket.setStatus(SupportStatus.IN_PROGRESS);
        ticket.setAssignedToUserId(currentUser.getUserId());
        ticket.setAssignedToName(currentUser.getFullName());
        ticket.setUpdatedAt(LocalDateTime.now(clock));
        ticketRepository.save(ticket);

        auditLogSender.sendAudit(AuditAction.SUPPORT_TICKET_STARTED, LogisticsConstants.AUDIT_ENTITY_SUPPORT_TICKET,
                ticketId, currentUser.getUserId() + " started work on " + ticketId);
        return toResponse(ticket);
    }

    /** OPEN or IN_PROGRESS -> RESOLVED with notes. The renter of the ticket (if any) is told. */
    @Transactional
    public SupportTicketResponse resolveTicket(String ticketId, ResolveSupportTicketRequest request) {
        SupportTicket ticket = findTicketForUpdate(ticketId);
        if (ticket.getStatus() == SupportStatus.RESOLVED) {
            throw new BusinessException(String.format(LogisticsConstants.SUPPORT_TICKET_RESOLVED_MESSAGE, ticketId));
        }
        AuthenticatedUser currentUser = accessGuard.currentUser();
        LocalDateTime now = LocalDateTime.now(clock);
        ticket.setStatus(SupportStatus.RESOLVED);
        ticket.setResolutionNotes(request.getResolutionNotes().trim());
        ticket.setResolvedBy(currentUser.getUserId());
        ticket.setResolvedAt(now);
        if (ticket.getAssignedToUserId() == null) {
            ticket.setAssignedToUserId(currentUser.getUserId());
            ticket.setAssignedToName(currentUser.getFullName());
        }
        ticket.setUpdatedAt(now);
        ticketRepository.save(ticket);

        auditLogSender.sendAudit(AuditAction.SUPPORT_TICKET_RESOLVED, LogisticsConstants.AUDIT_ENTITY_SUPPORT_TICKET,
                ticketId, currentUser.getUserId() + " resolved " + ticketId);
        notifyRenterOfResolution(ticket);
        return toResponse(ticket);
    }

    private void notifyRenterOfResolution(SupportTicket ticket) {
        if (ticket.getRenterId() == null) {
            return;
        }
        String linkPath = LogisticsConstants.LINK_RENTER_RENTALS;
        if (ticket.getRentalId() != null) {
            linkPath = LogisticsConstants.LINK_RENTER_RENTALS + "/" + ticket.getRentalId();
        }
        notificationSender.sendToRenter(ticket.getRenterId(), AlertSeverity.INFO,
                "Support ticket resolved (" + ticket.getTicketId() + ")",
                "Your ticket \"" + ticket.getSubject() + "\" was resolved. The resolution notes are on the rental page.",
                linkPath, ticket.getTicketId());
    }

    private List<SupportTicket> loadVisibleTickets() {
        if (accessGuard.isExternalRenter()) {
            return ticketRepository.findByRenterIdOrderByCreatedAtDescTicketIdDesc(accessGuard.currentUserId());
        }
        return ticketRepository.findAllByOrderByCreatedAtDescTicketIdDesc();
    }

    private void checkCanSee(SupportTicket ticket) {
        if (accessGuard.isExternalRenter() && !Objects.equals(accessGuard.currentUserId(), ticket.getRenterId())) {
            throw new ForbiddenException(LogisticsConstants.NOT_OWN_SUPPORT_TICKET_MESSAGE);
        }
    }

    private boolean matchesFilters(SupportTicket ticket, SupportStatus status, SupportPriority priority,
                                   SupportCategory category, String rentalId) {
        if (status != null && ticket.getStatus() != status) {
            return false;
        }
        if (priority != null && ticket.getPriority() != priority) {
            return false;
        }
        if (category != null && ticket.getCategory() != category) {
            return false;
        }
        boolean hasRentalFilter = rentalId != null && !rentalId.isBlank();
        return !hasRentalFilter || rentalId.trim().equals(ticket.getRentalId());
    }

    /** The "can" flags are for the caller: only Logistics may start (OPEN) or resolve (not RESOLVED). */
    private SupportTicketResponse toResponse(SupportTicket ticket) {
        boolean isLogistics = RoleConstants.LOGISTICS.equals(accessGuard.currentUser().getRoleId());
        boolean canStart = isLogistics && ticket.getStatus() == SupportStatus.OPEN;
        boolean canResolve = isLogistics && ticket.getStatus() != SupportStatus.RESOLVED;
        return SupportTicketMapper.toResponse(ticket, canStart, canResolve);
    }

    private SupportTicket findTicket(String ticketId) {
        return ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Support ticket", ticketId));
    }

    private SupportTicket findTicketForUpdate(String ticketId) {
        return ticketRepository.findByIdForUpdate(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Support ticket", ticketId));
    }
}
