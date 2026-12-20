package com.equipcare.inventory.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.inventory.dto.AssetResponse;
import com.equipcare.inventory.dto.ReadinessSummaryResponse;
import com.equipcare.inventory.dto.ReadinessUpdateRequest;
import com.equipcare.inventory.enums.ReadinessFilter;
import com.equipcare.inventory.service.AssetReadinessUpdateService;
import com.equipcare.inventory.service.ReadinessQueryService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Phase 4 readiness API: the readiness list and KPI counts, and the update that maintenance-service
 * sends after a maintenance, calibration, inspection or sanitization check.
 */
@RestController
@RequestMapping("/api/inventory")
public class ReadinessController {

    private final ReadinessQueryService readinessQueryService;
    private final AssetReadinessUpdateService readinessUpdateService;

    public ReadinessController(ReadinessQueryService readinessQueryService,
                               AssetReadinessUpdateService readinessUpdateService) {
        this.readinessQueryService = readinessQueryService;
        this.readinessUpdateService = readinessUpdateService;
    }

    /** ?filter= is optional (BLOCKED, MAINTENANCE_DUE, ...). Empty = every asset that is not retired or lost. */
    @GetMapping("/readiness")
    @PreAuthorize(RoleConstants.IS_READINESS_VIEWER)
    public List<AssetResponse> listReadiness(@RequestParam(required = false) ReadinessFilter filter) {
        return readinessQueryService.listAssets(filter);
    }

    @GetMapping("/readiness/summary")
    @PreAuthorize(RoleConstants.IS_READINESS_VIEWER)
    public ReadinessSummaryResponse getReadinessSummary() {
        return readinessQueryService.getSummary();
    }

    @PostMapping("/assets/{assetId}/readiness")
    @PreAuthorize(RoleConstants.IS_READINESS_UPDATER)
    public AssetResponse updateReadiness(@PathVariable String assetId,
                                         @Valid @RequestBody ReadinessUpdateRequest request) {
        return readinessUpdateService.updateReadiness(assetId, request);
    }
}
