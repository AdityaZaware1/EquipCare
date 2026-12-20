package com.equipcare.rental.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** GET /api/rental/dashboard/hospital-summary (the Hospital Manager's own hospital). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HospitalRentalSummaryResponse {

    private long catalogItems;
    private long publishedItems;
    /** 0 when inventory-service cannot be reached (readiness unknown). */
    private long bookableItems;
    private long reservedItems;
    private long pendingRequests;
    private long awaitingDispatch;
    /** Rentals on the way or with a renter (DISPATCHED + ACTIVE). */
    private long activeRentals;
    private long pendingExtensions;
    /** Returns delivered to the hospital, waiting for the receipt confirmation. */
    private long returnsToConfirm;
    /** Returns whose device is in maintenance / sanitization checks. */
    private long returnsInChecks;
}
