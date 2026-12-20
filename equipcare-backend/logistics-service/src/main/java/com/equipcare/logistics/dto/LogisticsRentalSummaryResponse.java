package com.equipcare.logistics.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** GET /api/logistics/dashboard/rental-summary: the KPI cards of the logistics dashboard. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LogisticsRentalSummaryResponse {

    private long pendingJobs;
    private long assignedJobs;
    private long activeDeliveries;
    /** Deliveries at REACHED_DESTINATION, waiting for the receiver's OTP. */
    private long awaitingOtp;
    private long completedToday;
    private long availableDrivers;
}
