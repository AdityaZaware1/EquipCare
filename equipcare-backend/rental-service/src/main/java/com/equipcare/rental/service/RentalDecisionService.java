package com.equipcare.rental.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.rental.constants.RentalConstants;
import com.equipcare.rental.dto.RentalDecisionRequest;
import com.equipcare.rental.dto.RentalRequestResponse;
import com.equipcare.rental.entity.Rental;
import com.equipcare.rental.entity.RentalRequest;
import com.equipcare.rental.enums.AlertSeverity;
import com.equipcare.rental.enums.AuditAction;
import com.equipcare.rental.enums.RentalRequestStatus;
import com.equipcare.rental.enums.RentalStatus;
import com.equipcare.rental.repository.RentalRepository;
import com.equipcare.rental.repository.RentalRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * The owning Hospital Manager approves or rejects a PENDING rental request
 * (port of decideHospitalRentalRequest in shared/rental-ui.js).
 *
 *   - Approve: request APPROVED + a new rental AWAITING_DISPATCH + (Phase 6) a RENTAL_DELIVERY job in
 *     logistics-service (which notifies the logistics team). The device stays RESERVED until a driver is assigned.
 *     If logistics-service fails, the approval is rolled back (503 / its error).
 *   - Reject (notes required): request REJECTED, the device becomes AVAILABLE again.
 */
@Service
public class RentalDecisionService {

    private final RentalRequestRepository requestRepository;
    private final RentalRepository rentalRepository;
    private final CatalogHoldService catalogHoldService;
    private final RentalResponseAssembler responseAssembler;
    private final RentalAccessGuard accessGuard;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final DeliveryJobRequester deliveryJobRequester;
    private final Clock clock;

    public RentalDecisionService(RentalRequestRepository requestRepository,
                                 RentalRepository rentalRepository,
                                 CatalogHoldService catalogHoldService,
                                 RentalResponseAssembler responseAssembler,
                                 RentalAccessGuard accessGuard,
                                 AuditLogSender auditLogSender,
                                 NotificationSender notificationSender,
                                 DeliveryJobRequester deliveryJobRequester,
                                 Clock clock) {
        this.requestRepository = requestRepository;
        this.rentalRepository = rentalRepository;
        this.catalogHoldService = catalogHoldService;
        this.responseAssembler = responseAssembler;
        this.accessGuard = accessGuard;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.deliveryJobRequester = deliveryJobRequester;
        this.clock = clock;
    }

    @Transactional
    public RentalRequestResponse decide(String requestId, RentalDecisionRequest decision) {
        RentalRequest request = requestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Rental request", requestId));
        accessGuard.checkOwnHospital(request.getHospitalId(), RentalConstants.OTHER_HOSPITAL_REQUEST_MESSAGE);
        RentalRequestService.checkPending(request);

        String notes = emptyToNull(decision.getNotes());
        LocalDateTime now = LocalDateTime.now(clock);
        request.setDecisionNotes(notes);
        request.setDecidedBy(accessGuard.currentUserId());
        request.setDecidedAt(now);
        request.setUpdatedAt(now);

        if (Boolean.TRUE.equals(decision.getApprove())) {
            approve(request, now);
        } else {
            reject(request, notes);
        }
        return responseAssembler.toRequestResponse(request);
    }

    private void approve(RentalRequest request, LocalDateTime now) {
        request.setStatus(RentalRequestStatus.APPROVED);
        requestRepository.save(request);
        Rental rental = buildRental(request, now);
        // saveAndFlush: our own database errors happen BEFORE logistics-service creates the job.
        rentalRepository.saveAndFlush(rental);
        rental.setDeliveryJobId(deliveryJobRequester.createDeliveryJob(rental));
        rentalRepository.save(rental);

        String requestId = request.getRequestId();
        auditLogSender.sendAudit(AuditAction.RENTAL_APPROVED, RentalConstants.AUDIT_ENTITY_RENTAL_REQUEST, requestId,
                request.getHospitalId() + " approved " + requestId + "; rental " + rental.getRentalId()
                        + " awaiting dispatch");
        notificationSender.sendToRenter(request.getRenterId(), AlertSeverity.INFO,
                "Rental approved — contract " + request.getContractNo(),
                "Your rental request " + requestId + " was approved. Rental " + rental.getRentalId()
                        + " is waiting for dispatch (" + request.getStartDate() + " to " + request.getEndDate() + ").",
                RentalConstants.LINK_RENTER_REQUESTS, requestId);
    }

    private void reject(RentalRequest request, String notes) {
        if (notes == null) {
            throw new BusinessException(RentalConstants.REJECT_NOTES_REQUIRED_MESSAGE);
        }
        String requestId = request.getRequestId();
        catalogHoldService.releaseHold(request.getCatalogItemId(), requestId);
        request.setStatus(RentalRequestStatus.REJECTED);
        requestRepository.save(request);

        auditLogSender.sendAudit(AuditAction.RENTAL_REJECTED, RentalConstants.AUDIT_ENTITY_RENTAL_REQUEST, requestId,
                request.getHospitalId() + " rejected " + requestId + ": " + notes);
        notificationSender.sendToRenter(request.getRenterId(), AlertSeverity.WARNING,
                "Rental request " + requestId + " rejected",
                "Your rental request " + requestId + " was declined: " + notes,
                RentalConstants.LINK_RENTER_REQUESTS, requestId);
    }

    private Rental buildRental(RentalRequest request, LocalDateTime now) {
        Rental rental = new Rental();
        rental.setRentalId(String.format(RentalConstants.RENTAL_ID_FORMAT, rentalRepository.getNextRentalNumber()));
        rental.setRequestId(request.getRequestId());
        rental.setContractNo(request.getContractNo());
        rental.setRenterId(request.getRenterId());
        rental.setRenterName(request.getRenterName());
        rental.setCatalogItemId(request.getCatalogItemId());
        rental.setAssetId(request.getAssetId());
        rental.setHospitalId(request.getHospitalId());
        rental.setFacilityName(request.getFacilityName());
        rental.setDeliveryAddress(request.getDeliveryAddress());
        rental.setStartDate(request.getStartDate());
        rental.setEndDate(request.getEndDate());
        rental.setTotalCost(request.getRentalCost());
        rental.setStatus(RentalStatus.AWAITING_DISPATCH);
        rental.setCreatedAt(now);
        rental.setUpdatedAt(now);
        return rental;
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
