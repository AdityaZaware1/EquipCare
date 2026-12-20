package com.equipcare.maintenance.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.maintenance.dto.AutoTicketsRequest;
import com.equipcare.maintenance.dto.AutoTicketsResponse;
import com.equipcare.maintenance.service.AutoTicketService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Phase 7 internal endpoint: called by inventory-service's ASSET_SCHEDULE_CHECK job with the system token
 * (or by the Group Admin / Inventory Manager for a manual try).
 */
@RestController
@RequestMapping("/api/maintenance/internal")
public class AutoTicketController {

    private final AutoTicketService autoTicketService;

    public AutoTicketController(AutoTicketService autoTicketService) {
        this.autoTicketService = autoTicketService;
    }

    @PostMapping("/auto-tickets")
    @PreAuthorize(RoleConstants.IS_AUTO_TICKET_CREATOR)
    public AutoTicketsResponse createAutoTickets(@Valid @RequestBody AutoTicketsRequest request) {
        return autoTicketService.createAutoTickets(request);
    }
}
