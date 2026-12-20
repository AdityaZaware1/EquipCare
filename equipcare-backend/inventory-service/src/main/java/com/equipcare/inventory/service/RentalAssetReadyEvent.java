package com.equipcare.inventory.service;

/**
 * Published when a readiness update makes a RENTAL_POOL asset AVAILABLE.
 * RentalAssetReadyNotifier tells rental-service AFTER the database commit (see there why).
 *
 * @param assetId the asset that became AVAILABLE
 */
public record RentalAssetReadyEvent(String assetId) {
}
