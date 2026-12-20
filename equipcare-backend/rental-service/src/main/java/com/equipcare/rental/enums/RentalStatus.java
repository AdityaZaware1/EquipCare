package com.equipcare.rental.enums;

/**
 * Life of a rental (an approved request):
 *   AWAITING_DISPATCH -> DISPATCHED (driver assigned) -> ACTIVE (renter gave the OTP)
 *   -> RETURN_REQUESTED (renter return / hospital recall) -> RETURN_IN_TRANSIT (pickup driver assigned)
 *   -> RETURNED_TO_HOSPITAL (hospital gave the OTP) -> RETURNED_PENDING_CHECKS (receipt confirmed, maintenance
 *   + sanitization running) -> RETURNED (device ready again).
 */
public enum RentalStatus {
    AWAITING_DISPATCH,
    DISPATCHED,
    ACTIVE,
    RETURN_REQUESTED,
    RETURN_IN_TRANSIT,
    RETURNED_TO_HOSPITAL,
    RETURNED_PENDING_CHECKS,
    RETURNED
}
