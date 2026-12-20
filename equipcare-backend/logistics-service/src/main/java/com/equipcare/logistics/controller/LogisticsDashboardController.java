package com.equipcare.logistics.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.logistics.dto.LogisticsRentalSummaryResponse;
import com.equipcare.logistics.service.LogisticsDashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** KPI numbers for the logistics dashboard (rental deliveries and return pickups). */
@RestController
@RequestMapping("/api/logistics/dashboard")
public class LogisticsDashboardController {

    private final LogisticsDashboardService dashboardService;

    public LogisticsDashboardController(LogisticsDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/rental-summary")
    @PreAuthorize(RoleConstants.IS_LOGISTICS_OR_GROUP_ADMIN)
    public LogisticsRentalSummaryResponse getRentalSummary() {
        return dashboardService.getRentalSummary();
    }
}
