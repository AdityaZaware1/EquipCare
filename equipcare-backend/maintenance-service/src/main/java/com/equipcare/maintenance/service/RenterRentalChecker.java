package com.equipcare.maintenance.service;

import com.equipcare.common.exception.ForbiddenException;
import com.equipcare.common.exception.ServiceUnavailableException;
import com.equipcare.maintenance.client.RentalServiceClient;
import com.equipcare.maintenance.constants.MaintenanceConstants;
import com.equipcare.maintenance.dto.RentalSummary;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Phase 6: a renter may raise a ticket or sanitization request only for a device of their OWN ACTIVE rental.
 * rental-service is asked with the renter's own token, so it only returns that renter's rentals.
 */
@Component
public class RenterRentalChecker {

    private final RentalServiceClient rentalServiceClient;

    public RenterRentalChecker(RentalServiceClient rentalServiceClient) {
        this.rentalServiceClient = rentalServiceClient;
    }

    /**
     * Returns the renter's ACTIVE rental of this asset (and of this rental id, when one is given).
     * 403 when there is none, 503 when rental-service cannot be reached.
     */
    public RentalSummary findOwnActiveRental(String assetId, String rentalId) {
        List<RentalSummary> activeRentals = loadActiveRentals();
        for (RentalSummary rental : activeRentals) {
            boolean sameAsset = assetId.equals(rental.getAssetId());
            boolean sameRental = rentalId == null || rentalId.isBlank() || rentalId.trim().equals(rental.getRentalId());
            if (sameAsset && sameRental) {
                return rental;
            }
        }
        throw new ForbiddenException(MaintenanceConstants.NOT_OWN_ACTIVE_RENTAL_MESSAGE);
    }

    private List<RentalSummary> loadActiveRentals() {
        try {
            return rentalServiceClient.listRentals(MaintenanceConstants.RENTAL_STATUS_ACTIVE);
        } catch (RuntimeException exception) {
            throw new ServiceUnavailableException(MaintenanceConstants.RENTAL_SERVICE_DOWN_MESSAGE, exception);
        }
    }
}
