package com.equipcare.logistics.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.constants.SecurityConstants;
import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ForbiddenException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.logistics.constants.LogisticsConstants;
import com.equipcare.logistics.dto.CreateSupportTicketRequest;
import com.equipcare.logistics.entity.Delivery;
import com.equipcare.logistics.entity.LogisticsJob;
import com.equipcare.logistics.entity.SupportTicket;
import com.equipcare.logistics.enums.AlertSeverity;
import com.equipcare.logistics.enums.AuditAction;
import com.equipcare.logistics.enums.SupportCategory;
import com.equipcare.logistics.enums.SupportPriority;
import com.equipcare.logistics.enums.SupportSource;
import com.equipcare.logistics.enums.SupportStatus;
import com.equipcare.logistics.repository.DeliveryRepository;
import com.equipcare.logistics.repository.LogisticsJobRepository;
import com.equipcare.logistics.repository.SupportTicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Phase 7: creates support tickets: by a Logistics user, by a renter (only about their OWN delivery or
 * rental) and by the overdue-delivery job. Delivery, job, rental, equipment, hospital and renter always
 * come from our own delivery / job rows, never from what React sends.
 */
@Service
public class SupportTicketCreator {

    private final SupportTicketRepository ticketRepository;
    private final DeliveryRepository deliveryRepository;
    private final LogisticsJobRepository jobRepository;
    private final LogisticsAccessGuard accessGuard;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final Clock clock;

    public SupportTicketCreator(SupportTicketRepository ticketRepository,
                                DeliveryRepository deliveryRepository,
                                LogisticsJobRepository jobRepository,
                                LogisticsAccessGuard accessGuard,
                                AuditLogSender auditLogSender,
                                NotificationSender notificationSender,
                                Clock clock) {
        this.ticketRepository = ticketRepository;
        this.deliveryRepository = deliveryRepository;
        this.jobRepository = jobRepository;
        this.accessGuard = accessGuard;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.clock = clock;
    }

    /** POST /support-tickets by a Logistics user or a renter. Returns the saved ticket. */
    @Transactional
    public SupportTicket createByUser(CreateSupportTicketRequest request) {
        boolean raisedByRenter = accessGuard.isExternalRenter();
        String deliveryId = emptyToNull(request.getDeliveryId());
        String rentalId = emptyToNull(request.getRentalId());
        if (raisedByRenter) {
            checkRenterRules(request, deliveryId, rentalId);
        }

        Delivery delivery = findDeliveryOrNull(deliveryId);
        LogisticsJob job = findJobFor(delivery, rentalId, raisedByRenter);
        if (delivery == null && job != null) {
            delivery = deliveryRepository.findByJobId(job.getJobId()).orElse(null);
        }
        if (raisedByRenter && (job == null || !Objects.equals(job.getRenterId(), accessGuard.currentUserId()))) {
            throw new ForbiddenException(LogisticsConstants.NOT_OWN_RENTAL_MESSAGE);
        }

        AuthenticatedUser currentUser = accessGuard.currentUser();
        SupportSource source = raisedByRenter ? SupportSource.RENTER : SupportSource.LOGISTICS;
        SupportTicket ticket = buildTicket(delivery, job, rentalId, source, currentUser.getUserId(),
                currentUser.getFullName());
        ticket.setCategory(request.getCategory());
        ticket.setPriority(request.getPriority());
        ticket.setSubject(request.getSubject().trim());
        ticket.setDescription(request.getDescription().trim());
        ticketRepository.save(ticket);

        sendRaisedAudit(ticket);
        if (raisedByRenter) {
            notifyLogisticsTeam(ticket, AlertSeverity.WARNING,
                    "New support ticket from a renter (" + ticket.getTicketId() + ")");
        }
        return ticket;
    }

    /**
     * Used by the OVERDUE_DELIVERY_CHECK job (runs as the system user): one HIGH DELAY ticket for a late delivery.
     * The caller checks first that the system has not raised one for this delivery yet.
     */
    @Transactional
    public SupportTicket createOverdueDeliveryTicket(Delivery delivery, int overdueHours) {
        LogisticsJob job = jobRepository.findById(delivery.getJobId()).orElse(null);
        SupportTicket ticket = buildTicket(delivery, job, null, SupportSource.SYSTEM,
                SecurityConstants.SYSTEM_USER_ID, SecurityConstants.SYSTEM_USER_FULL_NAME);
        ticket.setCategory(SupportCategory.DELAY);
        ticket.setPriority(SupportPriority.HIGH);
        ticket.setSubject(String.format(LogisticsConstants.OVERDUE_DELIVERY_SUBJECT_FORMAT, delivery.getDeliveryId()));
        ticket.setDescription("Delivery " + delivery.getDeliveryId() + " (stage " + delivery.getStage().getLabel()
                + ") was expected at " + delivery.getExpectedArrivalAt() + " and is more than " + overdueHours
                + " hours late. Please contact the driver and the receiver.");
        ticketRepository.save(ticket);

        sendRaisedAudit(ticket);
        notifyLogisticsTeam(ticket, AlertSeverity.URGENT, ticket.getSubject());
        return ticket;
    }

    /** A renter must name a delivery or rental, and may not choose URGENT. */
    private void checkRenterRules(CreateSupportTicketRequest request, String deliveryId, String rentalId) {
        if (request.getPriority() == SupportPriority.URGENT) {
            throw new BusinessException(LogisticsConstants.RENTER_CANNOT_USE_URGENT_MESSAGE);
        }
        if (deliveryId == null && rentalId == null) {
            throw new BusinessException(LogisticsConstants.RENTER_NEEDS_DELIVERY_OR_RENTAL_MESSAGE);
        }
    }

    private Delivery findDeliveryOrNull(String deliveryId) {
        if (deliveryId == null) {
            return null;
        }
        return deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery", deliveryId));
    }

    /**
     * The job of the delivery; else the newest job of the rental (the leg that is going on now).
     * A rental id that does not match the delivery is a 400. Logistics may raise a ticket without a job.
     */
    private LogisticsJob findJobFor(Delivery delivery, String rentalId, boolean raisedByRenter) {
        if (delivery != null) {
            LogisticsJob job = jobRepository.findById(delivery.getJobId())
                    .orElseThrow(() -> new ResourceNotFoundException("Logistics job", delivery.getJobId()));
            if (rentalId != null && !rentalId.equals(job.getRentalId())) {
                throw new BusinessException(String.format(LogisticsConstants.DELIVERY_RENTAL_MISMATCH_MESSAGE,
                        delivery.getDeliveryId(), rentalId));
            }
            return job;
        }
        if (rentalId == null) {
            return null;
        }
        List<LogisticsJob> rentalJobs = jobRepository.findByRentalIdOrderByCreatedAtAscJobIdAsc(rentalId);
        if (rentalJobs.isEmpty()) {
            if (raisedByRenter) {
                throw new BusinessException(String.format(LogisticsConstants.NO_JOB_FOR_RENTAL_MESSAGE, rentalId));
            }
            return null;
        }
        return rentalJobs.get(rentalJobs.size() - 1);
    }

    /** Everything except category, priority, subject and description. */
    private SupportTicket buildTicket(Delivery delivery, LogisticsJob job, String rentalId, SupportSource source,
                                      String raisedByUserId, String raisedByName) {
        LocalDateTime now = LocalDateTime.now(clock);
        SupportTicket ticket = new SupportTicket();
        ticket.setTicketId(String.format(LogisticsConstants.SUPPORT_TICKET_ID_FORMAT,
                ticketRepository.getNextTicketNumber()));
        if (delivery != null) {
            ticket.setDeliveryId(delivery.getDeliveryId());
        }
        ticket.setRentalId(rentalId);
        if (job != null) {
            ticket.setJobId(job.getJobId());
            ticket.setRentalId(job.getRentalId());
            ticket.setEquipmentName(job.getEquipmentName());
            ticket.setHospitalId(job.getHospitalId());
            ticket.setRenterId(job.getRenterId());
        }
        ticket.setStatus(SupportStatus.OPEN);
        ticket.setSource(source);
        ticket.setRaisedByUserId(raisedByUserId);
        ticket.setRaisedByName(raisedByName);
        ticket.setCreatedAt(now);
        ticket.setUpdatedAt(now);
        return ticket;
    }

    private void sendRaisedAudit(SupportTicket ticket) {
        auditLogSender.sendAudit(AuditAction.SUPPORT_TICKET_RAISED, LogisticsConstants.AUDIT_ENTITY_SUPPORT_TICKET,
                ticket.getTicketId(), ticket.getRaisedByUserId() + " raised " + ticket.getTicketId() + " ("
                        + ticket.getCategory() + ", " + ticket.getPriority() + "): " + ticket.getSubject());
    }

    /** The Logistics team is central: role only, never a hospital. */
    private void notifyLogisticsTeam(SupportTicket ticket, AlertSeverity severity, String title) {
        String about = ticket.getDeliveryId() != null ? "delivery " + ticket.getDeliveryId() : "rental " + ticket.getRentalId();
        notificationSender.sendToRoles(List.of(RoleConstants.LOGISTICS), severity, title,
                ticket.getCategory().getLabel() + " about " + about + ": " + ticket.getSubject(),
                LogisticsConstants.LINK_LOGISTICS_SUPPORT_TICKET + ticket.getTicketId(), ticket.getTicketId());
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
