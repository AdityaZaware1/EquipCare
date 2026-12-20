package com.equipcare.rental.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.rental.constants.RentalConstants;
import com.equipcare.rental.dto.CreateReturnRequest;
import com.equipcare.rental.dto.ReturnResponse;
import com.equipcare.rental.entity.Rental;
import com.equipcare.rental.entity.ReturnRequest;
import com.equipcare.rental.enums.AlertSeverity;
import com.equipcare.rental.enums.AuditAction;
import com.equipcare.rental.enums.LogisticsJobPriority;
import com.equipcare.rental.enums.RentalStatus;
import com.equipcare.rental.enums.ReturnStatus;
import com.equipcare.rental.enums.ReturnType;
import com.equipcare.rental.repository.RentalRepository;
import com.equipcare.rental.repository.ReturnRequestRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** The renter asks to return an ACTIVE rental, and the return lists. */
@Service
public class ReturnRequestService {

    private final ReturnRequestRepository returnRepository;
    private final RentalRepository rentalRepository;
    private final ReturnStarter returnStarter;
    private final ReturnResponseAssembler responseAssembler;
    private final RentalAccessGuard accessGuard;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final Clock clock;
    private final LogisticsJobPriority returnPriority;

    public ReturnRequestService(ReturnRequestRepository returnRepository,
                                RentalRepository rentalRepository,
                                ReturnStarter returnStarter,
                                ReturnResponseAssembler responseAssembler,
                                RentalAccessGuard accessGuard,
                                AuditLogSender auditLogSender,
                                NotificationSender notificationSender,
                                Clock clock,
                                @Value("${app.rental.return-priority}") LogisticsJobPriority returnPriority) {
        this.returnRepository = returnRepository;
        this.rentalRepository = rentalRepository;
        this.returnStarter = returnStarter;
        this.responseAssembler = responseAssembler;
        this.accessGuard = accessGuard;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.clock = clock;
        this.returnPriority = returnPriority;
    }

    /** Empty pickup address = the rental's delivery address. The preferred date may not be in the past. */
    @Transactional
    public ReturnResponse requestReturn(String rentalId, CreateReturnRequest body) {
        Rental rental = rentalRepository.findByIdForUpdate(rentalId)
                .orElseThrow(() -> new ResourceNotFoundException("Rental", rentalId));
        accessGuard.checkOwnRenter(rental.getRenterId(), RentalConstants.NOT_OWN_RENTAL_MESSAGE);
        RentalStateChecks.checkRentalStatus(rental, RentalStatus.ACTIVE, "returned");
        LocalDate preferredDate = body.getPreferredDate();
        if (preferredDate != null && preferredDate.isBefore(LocalDate.now(clock))) {
            throw new BusinessException(RentalConstants.PREFERRED_DATE_IN_PAST_MESSAGE);
        }
        String pickupAddress = emptyToNull(body.getPickupAddress());
        if (pickupAddress == null) {
            pickupAddress = rental.getDeliveryAddress();
        }

        ReturnRequest returnRequest = returnStarter.startReturn(rental, ReturnType.CUSTOMER_REQUEST, preferredDate,
                pickupAddress, emptyToNull(body.getReason()), returnPriority);

        String returnId = returnRequest.getReturnId();
        auditLogSender.sendAudit(AuditAction.RETURN_REQUESTED, RentalConstants.AUDIT_ENTITY_RETURN, returnId,
                rental.getRenterId() + " asked to return " + rentalId + " (" + rental.getAssetId() + ")");
        notificationSender.sendToHospitalManager(rental.getHospitalId(), AlertSeverity.INFO,
                "Return requested for rental " + rentalId,
                rental.getFacilityName() + " is returning " + rental.getAssetId() + ". Logistics will pick it up"
                        + " and you will receive the handover OTP.",
                RentalConstants.LINK_HOSPITAL_RETURNS, returnId);
        return responseAssembler.toReturnResponse(returnRequest);
    }

    /** Newest first; status optional. Renters: own; Hospital Managers: own hospital; Inventory Manager / admin: all. */
    @Transactional(readOnly = true)
    public List<ReturnResponse> listReturns(ReturnStatus status) {
        List<ReturnRequest> matchingReturns = new ArrayList<>();
        for (ReturnRequest returnRequest : loadVisibleReturns()) {
            if (status == null || returnRequest.getStatus() == status) {
                matchingReturns.add(returnRequest);
            }
        }
        return responseAssembler.toReturnResponses(matchingReturns);
    }

    private List<ReturnRequest> loadVisibleReturns() {
        if (accessGuard.isExternalRenter()) {
            return returnRepository.findByRenterIdOrderByCreatedAtDescReturnIdDesc(accessGuard.currentUserId());
        }
        if (accessGuard.isHospitalManager()) {
            return returnRepository.findByHospitalIdOrderByCreatedAtDescReturnIdDesc(accessGuard.getOwnHospitalId());
        }
        return returnRepository.findAllByOrderByCreatedAtDescReturnIdDesc();
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
