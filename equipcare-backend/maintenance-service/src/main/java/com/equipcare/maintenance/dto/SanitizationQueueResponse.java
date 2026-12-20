package com.equipcare.maintenance.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.Map;

/** GET /api/maintenance/sanitization/queue: assets waiting for cleaning (inventory AssetResponse, passed through as-is) and open requests. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SanitizationQueueResponse {

    private List<Map<String, Object>> assetsPending;
    private List<SanitizationRequestResponse> openRequests;
}
