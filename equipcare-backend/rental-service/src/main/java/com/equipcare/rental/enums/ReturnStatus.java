package com.equipcare.rental.enums;

/**
 * Life of a return: RETURN_REQUESTED -> PICKUP_IN_TRANSIT -> DELIVERED_TO_HOSPITAL (OTP verified)
 * -> PENDING_CHECKS (Hospital Manager confirmed receipt) -> RETURNED (device ready again).
 */
public enum ReturnStatus {
    RETURN_REQUESTED,
    PICKUP_IN_TRANSIT,
    DELIVERED_TO_HOSPITAL,
    PENDING_CHECKS,
    RETURNED
}
