package com.equipcare.maintenance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/** GET /api/maintenance/dashboard/sanitization-summary. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SanitizationSummaryResponse {

    private long pendingRequests;
    private long assetsPending;
    private long certificatesThisMonth;
    private List<SanitizationRecordResponse> recentCertificates;
}
