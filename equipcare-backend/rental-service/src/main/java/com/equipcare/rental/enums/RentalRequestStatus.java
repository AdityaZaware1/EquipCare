package com.equipcare.rental.enums;

/**
 * Life of a renter's request. Only PENDING requests can be cancelled or decided.
 * RECALLED = the request was approved, but the hospital called the device back early (Phase 6).
 */
public enum RentalRequestStatus {
    PENDING,
    APPROVED,
    REJECTED,
    CANCELLED,
    RECALLED
}
