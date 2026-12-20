package com.equipcare.rental.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.rental.dto.CatalogReportRow;
import com.equipcare.rental.dto.HospitalReportResponse;
import com.equipcare.rental.service.HospitalReportService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Phase 7: the Branch Reports page. Hospital Manager: own hospital (hospitalId is ignored);
 * Inventory Manager and Group Admin: hospitalId is required.
 */
@RestController
@RequestMapping("/api/rental/reports/hospital")
@PreAuthorize(RoleConstants.IS_BRANCH_REPORT_VIEWER)
public class HospitalReportController {

    private final HospitalReportService reportService;

    public HospitalReportController(HospitalReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping
    public HospitalReportResponse getReport(@RequestParam(required = false) String hospitalId) {
        return reportService.getReport(hospitalId);
    }

    @GetMapping("/catalog-rows")
    public List<CatalogReportRow> getCatalogRows(@RequestParam(required = false) String hospitalId) {
        return reportService.getCatalogRows(hospitalId);
    }
}
