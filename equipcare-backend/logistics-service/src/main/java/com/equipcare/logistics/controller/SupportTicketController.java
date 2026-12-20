package com.equipcare.logistics.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.logistics.dto.CreateSupportTicketRequest;
import com.equipcare.logistics.dto.ResolveSupportTicketRequest;
import com.equipcare.logistics.dto.SupportTicketResponse;
import com.equipcare.logistics.dto.SupportTicketSummaryResponse;
import com.equipcare.logistics.enums.SupportCategory;
import com.equipcare.logistics.enums.SupportPriority;
import com.equipcare.logistics.enums.SupportStatus;
import com.equipcare.logistics.service.SupportTicketService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Phase 7: support tickets about deliveries and pickups (raised by Logistics, renters and the overdue job). */
@RestController
@RequestMapping("/api/logistics/support-tickets")
public class SupportTicketController {

    private final SupportTicketService supportTicketService;

    public SupportTicketController(SupportTicketService supportTicketService) {
        this.supportTicketService = supportTicketService;
    }

    /** Logistics / admin: all tickets. Renters: only their own. rentalId is an extra optional filter. */
    @GetMapping
    @PreAuthorize(RoleConstants.IS_SUPPORT_TICKET_VIEWER)
    public List<SupportTicketResponse> listTickets(@RequestParam(required = false) SupportStatus status,
                                                   @RequestParam(required = false) SupportPriority priority,
                                                   @RequestParam(required = false) SupportCategory category,
                                                   @RequestParam(required = false) String rentalId) {
        return supportTicketService.listTickets(status, priority, category, rentalId);
    }

    @GetMapping("/summary")
    @PreAuthorize(RoleConstants.IS_LOGISTICS_OR_GROUP_ADMIN)
    public SupportTicketSummaryResponse getSummary() {
        return supportTicketService.getSummary();
    }

    @GetMapping("/{ticketId}")
    @PreAuthorize(RoleConstants.IS_SUPPORT_TICKET_VIEWER)
    public SupportTicketResponse getTicket(@PathVariable String ticketId) {
        return supportTicketService.getTicket(ticketId);
    }

    @PostMapping
    @PreAuthorize(RoleConstants.IS_SUPPORT_TICKET_CREATOR)
    @ResponseStatus(HttpStatus.CREATED)
    public SupportTicketResponse createTicket(@Valid @RequestBody CreateSupportTicketRequest request) {
        return supportTicketService.createTicket(request);
    }

    @PostMapping("/{ticketId}/start")
    @PreAuthorize(RoleConstants.IS_LOGISTICS)
    public SupportTicketResponse startTicket(@PathVariable String ticketId) {
        return supportTicketService.startTicket(ticketId);
    }

    @PostMapping("/{ticketId}/resolve")
    @PreAuthorize(RoleConstants.IS_LOGISTICS)
    public SupportTicketResponse resolveTicket(@PathVariable String ticketId,
                                               @Valid @RequestBody ResolveSupportTicketRequest request) {
        return supportTicketService.resolveTicket(ticketId, request);
    }
}
