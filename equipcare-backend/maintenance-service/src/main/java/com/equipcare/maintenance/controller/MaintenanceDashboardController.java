package com.equipcare.maintenance.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.maintenance.dto.MaintenanceSummaryResponse;
import com.equipcare.maintenance.dto.SanitizationSummaryResponse;
import com.equipcare.maintenance.service.MaintenanceDashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** KPI numbers for the maintenance and sanitization dashboards. */
@RestController
@RequestMapping("/api/maintenance/dashboard")
public class MaintenanceDashboardController {

    private final MaintenanceDashboardService dashboardService;

    public MaintenanceDashboardController(MaintenanceDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/maintenance-summary")
    @PreAuthorize(RoleConstants.IS_MAINTENANCE_INVENTORY_OR_ADMIN)
    public MaintenanceSummaryResponse getMaintenanceSummary() {
        return dashboardService.getMaintenanceSummary();
    }

    @GetMapping("/sanitization-summary")
    @PreAuthorize(RoleConstants.IS_SANITIZATION_INVENTORY_OR_ADMIN)
    public SanitizationSummaryResponse getSanitizationSummary() {
        return dashboardService.getSanitizationSummary();
    }
}
