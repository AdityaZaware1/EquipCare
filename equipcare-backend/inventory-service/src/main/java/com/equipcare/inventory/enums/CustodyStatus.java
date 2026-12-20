package com.equipcare.inventory.enums;

/** Who is physically holding the asset. */
public enum CustodyStatus {
    HOSPITAL_CUSTODY,
    CENTRAL_WAREHOUSE,
    IN_TRANSIT_LOGISTICS,
    UNDER_INVESTIGATION,
    // Phase 6: a rental-pool device that is with an external renter
    WITH_RENTER
}
