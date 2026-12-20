package com.equipcare.rental.enums;

/** What we ask inventory-service to do with the asset of a catalog item (same names as inventory's enum). */
public enum RentalStatusAction {
    RESERVE,
    RELEASE,
    // Phase 6: delivery and return
    MARK_DISPATCHED,
    MARK_RENTED,
    MARK_RETURN_DISPATCHED,
    MARK_RETURNED
}
