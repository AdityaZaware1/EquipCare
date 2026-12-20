package com.equipcare.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.Map;

/** Numbers and alerts for the inventory dashboards (central and hospital). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventorySummaryResponse {

    /** All assets except RETIRED and LOST. */
    private long totalAssets;
    /** Every operational status with its count (0 when none, RETIRED and LOST included). */
    private Map<String, Long> byOperationalStatus;
    private Map<String, Long> byPoolType;
    /** hospitalId null = central warehouse. */
    private List<HospitalAssetCount> byHospital;
    private long maintenanceBlockedCount;
    private long reserveViolationCount;

    // ---- Phase 3: internal sharing (for a Hospital Manager: only their own hospital) ----
    /** Requests that are PENDING, AWAITING_AVAILABILITY or PARTIALLY_APPROVED. */
    private long openRequestCount;
    /** Open requests with priority URGENT. */
    private long urgentRequestCount;
    /** Transfers not finished yet: PENDING_LOGISTICS, PICKUP_SCHEDULED, IN_TRANSIT, DELIVERED. */
    private long activeTransferCount;
    /** Transfers DELIVERED but not yet confirmed by the receiving hospital. */
    private long awaitingReceiptCount;

    private List<DashboardAlert> alerts;
}
