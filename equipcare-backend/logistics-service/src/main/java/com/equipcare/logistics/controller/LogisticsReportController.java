package com.equipcare.logistics.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.logistics.dto.DeliveryReportRow;
import com.equipcare.logistics.dto.LogisticsReportSummaryResponse;
import com.equipcare.logistics.service.LogisticsReportService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Phase 7: the Logistics Reports page (numbers and CSV rows), for Logistics and the Group Admin. */
@RestController
@RequestMapping("/api/logistics/reports")
@PreAuthorize(RoleConstants.IS_LOGISTICS_OR_GROUP_ADMIN)
public class LogisticsReportController {

    private final LogisticsReportService reportService;

    public LogisticsReportController(LogisticsReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/summary")
    public LogisticsReportSummaryResponse getSummary(
            @RequestParam(defaultValue = "${app.report.default-months}") int months) {
        return reportService.getSummary(months);
    }

    @GetMapping("/deliveries")
    public List<DeliveryReportRow> getDeliveryRows() {
        return reportService.getDeliveryRows();
    }
}
