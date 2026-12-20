package com.equipcare.rental.dto;

import java.math.BigDecimal;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** GET /api/rental/reports/hospital: the numbers of the Branch Reports page, all computed from the database. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HospitalReportResponse {

    private String hospitalId;
    private String hospitalName;
    /** Sum of total_cost of all rentals of the hospital (rentals exist only after approval). */
    private BigDecimal rentalRevenue;
    /** Rentals that are RETURNED. */
    private BigDecimal earnedRevenue;
    /** All other rentals. */
    private BigDecimal openRevenue;
    /** Catalog items that are not AVAILABLE / all catalog items, integer percent. */
    private int utilizationRate;
    private long catalogAssets;
    /** DISPATCHED + ACTIVE (same rule as the dashboards). */
    private long activeRentals;
    private long completedRentals;
    /** Requests APPROVED or RECALLED (a recalled request was approved first). */
    private long approvedRequests;
    private long rejectedRequests;
    private long pendingRequests;
    private long extensionsApproved;
    private long recalls;
    /** Start to end date, both included, 1 decimal; null when the hospital has no rentals. */
    private Double averageRentalDays;
    private List<StatusBreakdownRow> statusBreakdown;
    private List<CategoryDistributionRow> categoryDistribution;
    private List<MonthlyRevenueRow> monthlyRevenue;
    private List<TopEquipmentRow> topEquipment;
}
