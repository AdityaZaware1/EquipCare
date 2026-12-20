package com.equipcare.rental.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.rental.constants.RentalConstants;
import com.equipcare.rental.dto.RentalResponse;
import com.equipcare.rental.entity.Rental;
import com.equipcare.rental.enums.AuditAction;
import com.equipcare.rental.enums.RentalStatus;
import com.equipcare.rental.repository.RentalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Manual fallback for Inventory Manager / Group Admin: creates the missing delivery job of an
 * AWAITING_DISPATCH rental. Needed for rentals approved before Phase 6 existed (they have no job yet).
 * Safe to repeat: a rental that already has a job gets a 400.
 */
@Service
public class RentalDeliveryJobService {

    private final RentalRepository rentalRepository;
    private final DeliveryJobRequester deliveryJobRequester;
    private final RentalResponseAssembler responseAssembler;
    private final AuditLogSender auditLogSender;
    private final Clock clock;

    public RentalDeliveryJobService(RentalRepository rentalRepository,
                                    DeliveryJobRequester deliveryJobRequester,
                                    RentalResponseAssembler responseAssembler,
                                    AuditLogSender auditLogSender,
                                    Clock clock) {
        this.rentalRepository = rentalRepository;
        this.deliveryJobRequester = deliveryJobRequester;
        this.responseAssembler = responseAssembler;
        this.auditLogSender = auditLogSender;
        this.clock = clock;
    }

    @Transactional
    public RentalResponse createMissingDeliveryJob(String rentalId) {
        Rental rental = rentalRepository.findByIdForUpdate(rentalId)
                .orElseThrow(() -> new ResourceNotFoundException("Rental", rentalId));
        RentalStateChecks.checkRentalStatus(rental, RentalStatus.AWAITING_DISPATCH, "given a delivery job");
        if (rental.getDeliveryJobId() != null) {
            throw new BusinessException(String.format(RentalConstants.DELIVERY_JOB_EXISTS_MESSAGE, rentalId,
                    rental.getDeliveryJobId()));
        }
        rental.setDeliveryJobId(deliveryJobRequester.createDeliveryJob(rental));
        rental.setUpdatedAt(LocalDateTime.now(clock));
        rentalRepository.save(rental);

        auditLogSender.sendAudit(AuditAction.RENTAL_DELIVERY_JOB_CREATED, RentalConstants.AUDIT_ENTITY_RENTAL, rentalId,
                "Delivery job " + rental.getDeliveryJobId() + " created for " + rentalId);
        return responseAssembler.toRentalResponse(rental);
    }
}
