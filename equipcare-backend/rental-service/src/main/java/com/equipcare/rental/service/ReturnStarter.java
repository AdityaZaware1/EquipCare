package com.equipcare.rental.service;

import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.rental.constants.RentalConstants;
import com.equipcare.rental.entity.CatalogItem;
import com.equipcare.rental.entity.Rental;
import com.equipcare.rental.entity.ReturnRequest;
import com.equipcare.rental.enums.CatalogStatus;
import com.equipcare.rental.enums.LogisticsJobPriority;
import com.equipcare.rental.enums.RentalStatus;
import com.equipcare.rental.enums.ReturnStatus;
import com.equipcare.rental.enums.ReturnType;
import com.equipcare.rental.repository.CatalogItemRepository;
import com.equipcare.rental.repository.RentalRepository;
import com.equipcare.rental.repository.ReturnRequestRepository;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * The common part of "renter asks for a return" and "hospital recalls" (port of scheduleReturnPickup in
 * shared/rental-ui.js): a return RETURN_REQUESTED, rental RETURN_REQUESTED, catalog RETURN_IN_PROGRESS,
 * pending extension cancelled, and a RETURN_PICKUP job in logistics-service.
 * Runs inside the caller's transaction (the rental row must already be locked).
 */
@Component
public class ReturnStarter {

    private static final String EXTENSION_CANCEL_REASON = "Cancelled because the rental is being returned";

    private final ReturnRequestRepository returnRepository;
    private final RentalRepository rentalRepository;
    private final CatalogItemRepository catalogItemRepository;
    private final RentalExtensionService extensionService;
    private final DeliveryJobRequester deliveryJobRequester;
    private final RentalAccessGuard accessGuard;
    private final Clock clock;

    public ReturnStarter(ReturnRequestRepository returnRepository,
                         RentalRepository rentalRepository,
                         CatalogItemRepository catalogItemRepository,
                         RentalExtensionService extensionService,
                         DeliveryJobRequester deliveryJobRequester,
                         RentalAccessGuard accessGuard,
                         Clock clock) {
        this.returnRepository = returnRepository;
        this.rentalRepository = rentalRepository;
        this.catalogItemRepository = catalogItemRepository;
        this.extensionService = extensionService;
        this.deliveryJobRequester = deliveryJobRequester;
        this.accessGuard = accessGuard;
        this.clock = clock;
    }

    public ReturnRequest startReturn(Rental lockedRental, ReturnType returnType, LocalDate preferredDate,
                                     String pickupAddress, String reason, LogisticsJobPriority priority) {
        LocalDateTime now = LocalDateTime.now(clock);
        ReturnRequest returnRequest = buildReturn(lockedRental, returnType, preferredDate, pickupAddress, reason, now);
        returnRepository.saveAndFlush(returnRequest);

        lockedRental.setStatus(RentalStatus.RETURN_REQUESTED);
        lockedRental.setUpdatedAt(now);
        rentalRepository.saveAndFlush(lockedRental);
        markCatalogReturnInProgress(lockedRental.getCatalogItemId(), now);
        extensionService.cancelPendingExtensions(lockedRental.getRentalId(), EXTENSION_CANCEL_REASON);

        // Our own database work is flushed BEFORE logistics-service creates the job.
        returnRequest.setPickupJobId(deliveryJobRequester.createReturnPickupJob(lockedRental, returnRequest, priority));
        returnRepository.save(returnRequest);
        return returnRequest;
    }

    private ReturnRequest buildReturn(Rental rental, ReturnType returnType, LocalDate preferredDate,
                                      String pickupAddress, String reason, LocalDateTime now) {
        ReturnRequest returnRequest = new ReturnRequest();
        returnRequest.setReturnId(String.format(RentalConstants.RETURN_ID_FORMAT, returnRepository.getNextReturnNumber()));
        returnRequest.setRentalId(rental.getRentalId());
        returnRequest.setRenterId(rental.getRenterId());
        returnRequest.setHospitalId(rental.getHospitalId());
        returnRequest.setAssetId(rental.getAssetId());
        returnRequest.setReturnType(returnType);
        returnRequest.setStatus(ReturnStatus.RETURN_REQUESTED);
        returnRequest.setPreferredDate(preferredDate);
        returnRequest.setPickupAddress(pickupAddress);
        returnRequest.setReason(reason);
        returnRequest.setCreatedBy(accessGuard.currentUserId());
        returnRequest.setCreatedAt(now);
        returnRequest.setUpdatedAt(now);
        return returnRequest;
    }

    private void markCatalogReturnInProgress(String catalogItemId, LocalDateTime now) {
        CatalogItem item = catalogItemRepository.findByIdForUpdate(catalogItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Catalog item", catalogItemId));
        item.setCatalogStatus(CatalogStatus.RETURN_IN_PROGRESS);
        item.setUpdatedAt(now);
        catalogItemRepository.saveAndFlush(item);
    }
}
