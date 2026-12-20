package com.equipcare.inventory.enums;

/**
 * What rental-service asks inventory-service to do with a rental-pool asset.
 *   RESERVE  = a renter submitted a request (AVAILABLE -> RESERVED);
 *   RELEASE  = the request was cancelled or rejected (RESERVED -> checks decide);
 *   Phase 6:
 *   MARK_DISPATCHED        = a driver took it to the renter (RESERVED -> IN_TRANSIT);
 *   MARK_RENTED            = the renter received it (IN_TRANSIT -> RENTED, custody WITH_RENTER);
 *   MARK_RETURN_DISPATCHED = a driver collected it from the renter (RENTED -> IN_TRANSIT);
 *   MARK_RETURNED          = the Hospital Manager confirmed receipt (IN_TRANSIT -> hospital custody,
 *                            maintenance REQUIRED, sanitization PENDING, then the checks decide).
 */
public enum RentalStatusAction {
    RESERVE,
    RELEASE,
    MARK_DISPATCHED,
    MARK_RENTED,
    MARK_RETURN_DISPATCHED,
    MARK_RETURNED
}
