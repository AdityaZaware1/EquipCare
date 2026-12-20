package com.equipcare.inventory.enums;

/** Event types written into the asset history. */
public enum AssetEventType {
    ASSET_REGISTERED,
    ASSET_UPDATED,
    POOL_RECLASSIFIED,
    ASSET_RETIRED,
    MARKED_IN_USE,
    RELEASED_TO_AVAILABLE,
    RELEASED_FOR_SANITIZATION,
    // Phase 3: internal sharing
    ASSET_RESERVED,
    ALLOCATION_CANCELLED,
    TRANSFER_DISPATCHED,
    TRANSFER_DELIVERED,
    TRANSFER_RECEIVED,
    TRANSFER_REJECTED,
    TRANSFER_EXCEPTION,
    // Phase 4: maintenance and sanitization
    BIOMED_MAINTENANCE,
    BIOMED_CALIBRATION,
    BIOMED_INSPECTION,
    SANITIZATION_CERTIFIED,
    // Phase 5: rental marketplace (a renter's request holds the device, a cancel / reject frees it)
    RENTAL_RESERVED,
    RENTAL_RELEASED,
    // Phase 6: rental delivery and return (MARK_DISPATCHED / MARK_RETURN_DISPATCHED, MARK_RENTED, MARK_RETURNED)
    RENTAL_DISPATCHED,
    RENTAL_DELIVERED,
    RENTAL_RETURNED,
    // Phase 7: the ASSET_SCHEDULE_CHECK job changed the calibration status (VALID -> DUE_SOON, or -> EXPIRED)
    CALIBRATION_STATUS_CHANGED
}
