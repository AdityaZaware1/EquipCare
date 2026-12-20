package com.equipcare.rental.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/** GET /api/rental/dashboard/renter-summary. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RenterSummaryResponse {

    private long pendingRequests;
    private long approvedRequests;
    /** Rentals on the way or with the renter (DISPATCHED + ACTIVE). */
    private long activeRentals;
    private long cartCount;
    /** Returns not finished yet. */
    private long returnsInProgress;
    private long pendingExtensions;
    private List<RentalRequestResponse> recentRequests;
}
