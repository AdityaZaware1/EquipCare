package com.equipcare.rental.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.rental.constants.RentalConstants;
import com.equipcare.rental.dto.RentalResponse;
import com.equipcare.rental.dto.ReturnResponse;
import com.equipcare.rental.entity.CatalogItem;
import com.equipcare.rental.entity.Rental;
import com.equipcare.rental.entity.ReturnRequest;
import com.equipcare.rental.enums.AlertSeverity;
import com.equipcare.rental.enums.AuditAction;
import com.equipcare.rental.enums.CatalogStatus;
import com.equipcare.rental.enums.RentalStatus;
import com.equipcare.rental.enums.ReturnStatus;
import com.equipcare.rental.repository.CatalogItemRepository;
import com.equipcare.rental.repository.RentalRepository;
import com.equipcare.rental.repository.ReturnRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * The callbacks logistics-service makes (with the logistics user's token) while it moves a device:
 *   - dispatched (driver assigned): delivery leg -> rental DISPATCHED + asset IN_TRANSIT;
 *                                   return leg  -> return PICKUP_IN_TRANSIT + rental RETURN_IN_TRANSIT.
 *   - delivered (renter's OTP OK):  rental ACTIVE, catalog RENTED, asset RENTED (custody WITH_RENTER).
 *   - arrived (hospital's OTP OK):  return DELIVERED_TO_HOSPITAL, rental RETURNED_TO_HOSPITAL
 *                                   (the asset stays IN_TRANSIT until the Hospital Manager confirms receipt).
 * Each call is one transaction; if inventory-service fails, our change is rolled back and logistics gets the error.
 */
@Service
public class RentalCallbackService {

    private final RentalRepository rentalRepository;
    private final ReturnRequestRepository returnRepository;
    private final CatalogItemRepository catalogItemRepository;
    private final InventoryGateway inventoryGateway;
    private final RentalResponseAssembler rentalResponseAssembler;
    private final ReturnResponseAssembler returnResponseAssembler;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final Clock clock;

    public RentalCallbackService(RentalRepository rentalRepository,
                                 ReturnRequestRepository returnRepository,
                                 CatalogItemRepository catalogItemRepository,
                                 InventoryGateway inventoryGateway,
                                 RentalResponseAssembler rentalResponseAssembler,
                                 ReturnResponseAssembler returnResponseAssembler,
                                 AuditLogSender auditLogSender,
                                 NotificationSender notificationSender,
                                 Clock clock) {
        this.rentalRepository = rentalRepository;
        this.returnRepository = returnRepository;
        this.catalogItemRepository = catalogItemRepository;
        this.inventoryGateway = inventoryGateway;
        this.rentalResponseAssembler = rentalResponseAssembler;
        this.returnResponseAssembler = returnResponseAssembler;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.clock = clock;
    }

    /** returnId null = the delivery leg, otherwise the return pickup leg. */
    @Transactional
    public RentalResponse markDispatched(String rentalId, String returnId) {
        Rental rental = findRentalForUpdate(rentalId);
        if (returnId == null || returnId.isBlank()) {
            dispatchDelivery(rental);
        } else {
            dispatchReturnPickup(rental, returnId.trim());
        }
        return rentalResponseAssembler.toRentalResponse(rental);
    }

    @Transactional
    public RentalResponse markDelivered(String rentalId) {
        Rental rental = findRentalForUpdate(rentalId);
        RentalStateChecks.checkRentalStatus(rental, RentalStatus.DISPATCHED, "delivered");
        LocalDateTime now = LocalDateTime.now(clock);
        rental.setStatus(RentalStatus.ACTIVE);
        rental.setUpdatedAt(now);
        rentalRepository.saveAndFlush(rental);

        CatalogItem item = findCatalogItemForUpdate(rental.getCatalogItemId());
        item.setCatalogStatus(CatalogStatus.RENTED);
        item.setUpdatedAt(now);
        catalogItemRepository.saveAndFlush(item);

        inventoryGateway.markRented(rental.getAssetId(), rentalId);

        auditLogSender.sendAudit(AuditAction.RENTAL_DELIVERED, RentalConstants.AUDIT_ENTITY_RENTAL, rentalId,
                rentalId + " delivered to " + rental.getRenterId() + " (OTP verified); rental is ACTIVE");
        notificationSender.sendToRenter(rental.getRenterId(), AlertSeverity.INFO,
                "Rental " + rentalId + " is active",
                "Your equipment was delivered. The rental runs until " + rental.getEndDate() + ".",
                RentalConstants.LINK_RENTER_RENTALS, rentalId);
        notificationSender.sendToHospitalManager(rental.getHospitalId(), AlertSeverity.INFO,
                "Rental " + rentalId + " delivered",
                rental.getAssetId() + " was handed to " + rental.getFacilityName() + " (OTP verified).",
                RentalConstants.LINK_HOSPITAL_RENTAL_HISTORY, rentalId);
        return rentalResponseAssembler.toRentalResponse(rental);
    }

    @Transactional
    public ReturnResponse markReturnArrived(String returnId) {
        ReturnRequest returnRequest = findReturnForUpdate(returnId);
        RentalStateChecks.checkReturnStatus(returnRequest, ReturnStatus.PICKUP_IN_TRANSIT, "marked as arrived");
        Rental rental = findRentalForUpdate(returnRequest.getRentalId());
        LocalDateTime now = LocalDateTime.now(clock);
        returnRequest.setStatus(ReturnStatus.DELIVERED_TO_HOSPITAL);
        returnRequest.setUpdatedAt(now);
        returnRepository.save(returnRequest);
        rental.setStatus(RentalStatus.RETURNED_TO_HOSPITAL);
        rental.setUpdatedAt(now);
        rentalRepository.save(rental);

        auditLogSender.sendAudit(AuditAction.RETURN_ARRIVED, RentalConstants.AUDIT_ENTITY_RETURN, returnId,
                returnId + " of " + rental.getRentalId() + " arrived at " + rental.getHospitalId() + " (OTP verified)");
        notificationSender.sendToHospitalManager(rental.getHospitalId(), AlertSeverity.WARNING,
                "Confirm the return of " + rental.getAssetId(),
                "Return " + returnId + " (rental " + rental.getRentalId() + ") arrived. Please check the device "
                        + "and confirm the receipt.",
                RentalConstants.LINK_HOSPITAL_RETURNS, returnId);
        return returnResponseAssembler.toReturnResponse(returnRequest);
    }

    private void dispatchDelivery(Rental rental) {
        RentalStateChecks.checkRentalStatus(rental, RentalStatus.AWAITING_DISPATCH, "dispatched");
        rental.setStatus(RentalStatus.DISPATCHED);
        rental.setUpdatedAt(LocalDateTime.now(clock));
        rentalRepository.saveAndFlush(rental);
        inventoryGateway.markDispatched(rental.getAssetId(), rental.getRentalId());

        auditLogSender.sendAudit(AuditAction.RENTAL_DISPATCHED, RentalConstants.AUDIT_ENTITY_RENTAL,
                rental.getRentalId(), rental.getRentalId() + " dispatched to " + rental.getRenterId());
        notificationSender.sendToRenter(rental.getRenterId(), AlertSeverity.INFO,
                "Rental " + rental.getRentalId() + " is on the way",
                "A driver is bringing your equipment. You will receive a separate notification with the handover OTP.",
                RentalConstants.LINK_RENTER_RENTALS, rental.getRentalId());
    }

    private void dispatchReturnPickup(Rental rental, String returnId) {
        ReturnRequest returnRequest = findReturnForUpdate(returnId);
        if (!returnRequest.getRentalId().equals(rental.getRentalId())) {
            throw new BusinessException(String.format(RentalConstants.RETURN_OF_OTHER_RENTAL_MESSAGE, returnId,
                    rental.getRentalId()));
        }
        RentalStateChecks.checkReturnStatus(returnRequest, ReturnStatus.RETURN_REQUESTED, "dispatched");
        RentalStateChecks.checkRentalStatus(rental, RentalStatus.RETURN_REQUESTED, "picked up");
        LocalDateTime now = LocalDateTime.now(clock);
        returnRequest.setStatus(ReturnStatus.PICKUP_IN_TRANSIT);
        returnRequest.setUpdatedAt(now);
        returnRepository.saveAndFlush(returnRequest);
        rental.setStatus(RentalStatus.RETURN_IN_TRANSIT);
        rental.setUpdatedAt(now);
        rentalRepository.saveAndFlush(rental);
        inventoryGateway.markReturnDispatched(rental.getAssetId(), returnId);

        auditLogSender.sendAudit(AuditAction.RETURN_PICKUP_DISPATCHED, RentalConstants.AUDIT_ENTITY_RETURN, returnId,
                "Pickup of " + rental.getAssetId() + " for " + returnId + " dispatched");
        notificationSender.sendToRenter(rental.getRenterId(), AlertSeverity.INFO,
                "Pickup scheduled for rental " + rental.getRentalId(),
                "A driver is coming to collect the equipment (return " + returnId + ").",
                RentalConstants.LINK_RENTER_RENTALS, returnId);
    }

    private Rental findRentalForUpdate(String rentalId) {
        return rentalRepository.findByIdForUpdate(rentalId)
                .orElseThrow(() -> new ResourceNotFoundException("Rental", rentalId));
    }

    private ReturnRequest findReturnForUpdate(String returnId) {
        return returnRepository.findByIdForUpdate(returnId)
                .orElseThrow(() -> new ResourceNotFoundException("Return", returnId));
    }

    private CatalogItem findCatalogItemForUpdate(String catalogItemId) {
        return catalogItemRepository.findByIdForUpdate(catalogItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Catalog item", catalogItemId));
    }
}
