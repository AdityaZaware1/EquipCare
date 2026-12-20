package com.equipcare.maintenance.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.maintenance.dto.CertifyTicketRequest;
import com.equipcare.maintenance.dto.CreateTicketRequest;
import com.equipcare.maintenance.dto.TicketFeedbackRequest;
import com.equipcare.maintenance.dto.TicketResponse;
import com.equipcare.maintenance.enums.TicketStatus;
import com.equipcare.maintenance.service.MaintenanceTicketService;
import com.equipcare.maintenance.service.TicketCertificationService;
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

/** Maintenance tickets: list, raise (Hospital Manager), assign and certify (Maintenance), feedback. */
@RestController
@RequestMapping("/api/maintenance/tickets")
public class TicketController {

    private final MaintenanceTicketService ticketService;
    private final TicketCertificationService certificationService;

    public TicketController(MaintenanceTicketService ticketService, TicketCertificationService certificationService) {
        this.ticketService = ticketService;
        this.certificationService = certificationService;
    }

    @GetMapping
    @PreAuthorize(RoleConstants.IS_TICKET_VIEWER)
    public List<TicketResponse> listTickets(@RequestParam(required = false) TicketStatus status,
                                            @RequestParam(required = false) String assetId) {
        return ticketService.listTickets(status, assetId);
    }

    /** Hospital Manager for an own-hospital asset; Phase 6: renter for a device of their own ACTIVE rental. */
    @PostMapping
    @PreAuthorize(RoleConstants.IS_HOSPITAL_MANAGER_OR_EXTERNAL_RENTER)
    @ResponseStatus(HttpStatus.CREATED)
    public TicketResponse createTicket(@Valid @RequestBody CreateTicketRequest request) {
        return ticketService.createTicket(request);
    }

    /** The body may be empty: the ticket is assigned to the logged-in maintenance user. */
    @PostMapping("/{ticketId}/assign")
    @PreAuthorize(RoleConstants.IS_MAINTENANCE)
    public TicketResponse assignTicket(@PathVariable String ticketId) {
        return ticketService.assignToMe(ticketId);
    }

    @PostMapping("/{ticketId}/certify")
    @PreAuthorize(RoleConstants.IS_MAINTENANCE)
    public TicketResponse certifyTicket(@PathVariable String ticketId,
                                        @Valid @RequestBody CertifyTicketRequest request) {
        return certificationService.certify(ticketId, request);
    }

    /** Only the user who raised the ticket (checked in the service). */
    @PostMapping("/{ticketId}/feedback")
    @PreAuthorize(RoleConstants.IS_LOGGED_IN)
    public TicketResponse giveFeedback(@PathVariable String ticketId,
                                       @Valid @RequestBody TicketFeedbackRequest request) {
        return ticketService.giveFeedback(ticketId, request);
    }
}
