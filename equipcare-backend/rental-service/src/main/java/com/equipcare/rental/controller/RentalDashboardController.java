package com.equipcare.rental.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.rental.dto.HospitalRentalSummaryResponse;
import com.equipcare.rental.dto.RenterSummaryResponse;
import com.equipcare.rental.service.RentalDashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** KPI numbers for the renter dashboard and the Hospital Manager's rental catalog page. */
@RestController
@RequestMapping("/api/rental/dashboard")
public class RentalDashboardController {

    private final RentalDashboardService dashboardService;

    public RentalDashboardController(RentalDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/renter-summary")
    @PreAuthorize(RoleConstants.IS_EXTERNAL_RENTER)
    public RenterSummaryResponse getRenterSummary() {
        return dashboardService.getRenterSummary();
    }

    @GetMapping("/hospital-summary")
    @PreAuthorize(RoleConstants.IS_HOSPITAL_MANAGER)
    public HospitalRentalSummaryResponse getHospitalSummary() {
        return dashboardService.getHospitalSummary();
    }
}
