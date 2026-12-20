package com.equipcare.logistics.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** GET /api/logistics/reports/summary: the numbers of the Logistics Reports page, all computed from the database. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LogisticsReportSummaryResponse {

    /** Delivered / all deliveries, integer percent (0 when there are none). */
    private int completionRate;
    private long activeInTransit;
    private long completedHandovers;
    private long pendingAssignment;
    /** Dispatched -> delivered, in hours with 1 decimal (null when nothing was delivered yet). */
    private Double averageDeliveryHours;
    /** Delivered with 0 failed OTP attempts / delivered, integer percent. */
    private int otpFirstTrySuccessRate;
    /** Support tickets that are OPEN or IN_PROGRESS. */
    private long openSupportTickets;
    private List<MonthlyDeliveryTrend> monthlyTrend;
    private List<StageDistributionRow> stageDistribution;
    private List<DriverPerformanceRow> driverPerformance;
}
