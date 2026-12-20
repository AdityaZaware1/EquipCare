package com.equipcare.rental.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.rental.constants.RentalConstants;
import com.equipcare.rental.dto.ConfirmReceiptRequest;
import com.equipcare.rental.dto.PostReturnRequest;
import com.equipcare.rental.dto.PostReturnResult;
import com.equipcare.rental.dto.ReturnResponse;
import com.equipcare.rental.entity.Rental;
import com.equipcare.rental.entity.ReturnRequest;
import com.equipcare.rental.enums.AlertSeverity;
import com.equipcare.rental.enums.AuditAction;
import com.equipcare.rental.enums.RentalStatus;
import com.equipcare.rental.enums.ReturnStatus;
import com.equipcare.rental.repository.RentalRepository;
import com.equipcare.rental.repository.ReturnRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * The owning Hospital Manager confirms that a returned device arrived (port of "confirm return" in
 * shared/rental-ui.js): return PENDING_CHECKS, rental RETURNED_PENDING_CHECKS, then
 *   1. maintenance-service opens the POST_RETURN ticket + sanitization request (safe to repeat: it finds
 *      the existing ones by rental id), and
 *   2. inventory-service MARK_RETURNED (hospital custody, maintenance REQUIRED, sanitization PENDING, condition).
 * If either call fails, our change is rolled back and the Hospital Manager can simply try again.
 */
@Service
public class ReturnReceiptService {

    private final ReturnRequestRepository returnRepository;
    private final RentalRepository rentalRepository;
    private final MaintenanceGateway maintenanceGateway;
    private final InventoryGateway inventoryGateway;
    private final ReturnResponseAssembler responseAssembler;
    private final RentalAccessGuard accessGuard;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final Clock clock;

    public ReturnReceiptService(ReturnRequestRepository returnRepository,
                                RentalRepository rentalRepository,
                                MaintenanceGateway maintenanceGateway,
                                InventoryGateway inventoryGateway,
                                ReturnResponseAssembler responseAssembler,
                                RentalAccessGuard accessGuard,
                                AuditLogSender auditLogSender,
                                NotificationSender notificationSender,
                                Clock clock) {
        this.returnRepository = returnRepository;
        this.rentalRepository = rentalRepository;
        this.maintenanceGateway = maintenanceGateway;
        this.inventoryGateway = inventoryGateway;
        this.responseAssembler = responseAssembler;
        this.accessGuard = accessGuard;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.clock = clock;
    }

    @Transactional
    public ReturnResponse confirmReceipt(String returnId, ConfirmReceiptRequest body) {
        ReturnRequest returnRequest = returnRepository.findByIdForUpdate(returnId)
                .orElseThrow(() -> new ResourceNotFoundException("Return", returnId));
        accessGuard.checkOwnHospital(returnRequest.getHospitalId(), RentalConstants.OTHER_HOSPITAL_RETURN_MESSAGE);
        RentalStateChecks.checkReturnStatus(returnRequest, ReturnStatus.DELIVERED_TO_HOSPITAL, "confirmed");
        Rental rental = rentalRepository.findByIdForUpdate(returnRequest.getRentalId())
                .orElseThrow(() -> new ResourceNotFoundException("Rental", returnRequest.getRentalId()));

        LocalDateTime now = LocalDateTime.now(clock);
        String notes = emptyToNull(body.getNotes());
        returnRequest.setStatus(ReturnStatus.PENDING_CHECKS);
        returnRequest.setReceiptCondition(body.getCondition());
        returnRequest.setReceiptNotes(notes);
        returnRequest.setReceivedBy(accessGuard.currentUserId());
        returnRequest.setReceivedAt(now);
        returnRequest.setUpdatedAt(now);
        returnRepository.saveAndFlush(returnRequest);
        rental.setStatus(RentalStatus.RETURNED_PENDING_CHECKS);
        rental.setUpdatedAt(now);
        rentalRepository.saveAndFlush(rental);

        PostReturnResult checks = maintenanceGateway.createPostReturnChecks(buildPostReturnRequest(rental, body, notes));
        if (checks != null) {
            returnRequest.setPostReturnTicketId(checks.getTicketId());
            returnRequest.setPostReturnSanitizationId(checks.getSanitizationRequestId());
            returnRepository.save(returnRequest);
        }
        inventoryGateway.markReturned(rental.getAssetId(), returnId, body.getCondition().name());

        sendMessages(returnRequest, rental);
        return responseAssembler.toReturnResponse(returnRequest);
    }

    private PostReturnRequest buildPostReturnRequest(Rental rental, ConfirmReceiptRequest body, String notes) {
        return PostReturnRequest.builder()
                .assetId(rental.getAssetId())
                .hospitalId(rental.getHospitalId())
                .rentalId(rental.getRentalId())
                .condition(body.getCondition().name())
                .notes(notes)
                .build();
    }

    /** Maintenance and sanitization are central teams: role only, never a hospital. */
    private void sendMessages(ReturnRequest returnRequest, Rental rental) {
        String returnId = returnRequest.getReturnId();
        auditLogSender.sendAudit(AuditAction.RETURN_RECEIVED, RentalConstants.AUDIT_ENTITY_RETURN, returnId,
                rental.getHospitalId() + " received " + rental.getAssetId() + " (" + returnRequest.getReceiptCondition()
                        + ") for " + returnId + "; post-return checks opened");
        notificationSender.sendToRoles(List.of(RoleConstants.MAINTENANCE), AlertSeverity.WARNING,
                "Post-return check for " + rental.getAssetId(),
                "Rental " + rental.getRentalId() + " was returned to " + rental.getHospitalId() + " ("
                        + returnRequest.getReceiptCondition() + "). Ticket " + returnRequest.getPostReturnTicketId() + ".",
                RentalConstants.LINK_MAINTENANCE_QUEUE, returnRequest.getPostReturnTicketId());
        notificationSender.sendToRoles(List.of(RoleConstants.SANITIZATION), AlertSeverity.WARNING,
                "Sanitize returned " + rental.getAssetId(),
                "Rental " + rental.getRentalId() + " was returned to " + rental.getHospitalId()
                        + ". Sanitization request " + returnRequest.getPostReturnSanitizationId() + ".",
                RentalConstants.LINK_SANITIZATION_QUEUE, returnRequest.getPostReturnSanitizationId());
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
