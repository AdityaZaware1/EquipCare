package com.equipcare.inventory.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.inventory.dto.InventorySummaryResponse;
import com.equipcare.inventory.dto.LogisticsSummaryResponse;
import com.equipcare.inventory.service.InventoryDashboardService;
import com.equipcare.inventory.service.SharingDashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Numbers and alerts for the inventory dashboards (central, hospital and logistics).
 */
@RestController
@RequestMapping("/api/inventory/dashboard")
public class InventoryDashboardController {

    private final InventoryDashboardService inventoryDashboardService;
    private final SharingDashboardService sharingDashboardService;

    public InventoryDashboardController(InventoryDashboardService inventoryDashboardService,
                                        SharingDashboardService sharingDashboardService) {
        this.inventoryDashboardService = inventoryDashboardService;
        this.sharingDashboardService = sharingDashboardService;
    }

    /** ?hospitalId= is optional ("CENTRAL" = central warehouse). Hospital Managers always get their own hospital. */
    @GetMapping("/summary")
    @PreAuthorize(RoleConstants.IS_INVENTORY_MANAGER_ADMIN_OR_HOSPITAL_MANAGER)
    public InventorySummaryResponse getSummary(@RequestParam(required = false) String hospitalId) {
        return inventoryDashboardService.getSummary(hospitalId);
    }

    /** Transfer counts per status and the latest transfers, for the logistics dashboard. */
    @GetMapping("/logistics-summary")
    @PreAuthorize(RoleConstants.IS_LOGISTICS_OR_INVENTORY_MANAGER)
    public LogisticsSummaryResponse getLogisticsSummary() {
        return sharingDashboardService.getLogisticsSummary();
    }
}
