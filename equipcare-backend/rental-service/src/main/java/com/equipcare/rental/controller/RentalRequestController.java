package com.equipcare.rental.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.rental.dto.CancelRentalRequestRequest;
import com.equipcare.rental.dto.CreateRentalRequestRequest;
import com.equipcare.rental.dto.RentalDecisionRequest;
import com.equipcare.rental.dto.RentalRequestResponse;
import com.equipcare.rental.enums.RentalRequestStatus;
import com.equipcare.rental.service.RentalDecisionService;
import com.equipcare.rental.service.RentalRequestQueryService;
import com.equipcare.rental.service.RentalRequestService;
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

/** Rental requests: list / details, submit and cancel (renter), approve / reject (owning Hospital Manager). */
@RestController
@RequestMapping("/api/rental/requests")
public class RentalRequestController {

    private final RentalRequestQueryService queryService;
    private final RentalRequestService requestService;
    private final RentalDecisionService decisionService;

    public RentalRequestController(RentalRequestQueryService queryService,
                                   RentalRequestService requestService,
                                   RentalDecisionService decisionService) {
        this.queryService = queryService;
        this.requestService = requestService;
        this.decisionService = decisionService;
    }

    @GetMapping
    @PreAuthorize(RoleConstants.IS_CATALOG_VIEWER)
    public List<RentalRequestResponse> listRequests(@RequestParam(required = false) RentalRequestStatus status) {
        return queryService.listRequests(status);
    }

    @GetMapping("/{requestId}")
    @PreAuthorize(RoleConstants.IS_CATALOG_VIEWER)
    public RentalRequestResponse getRequest(@PathVariable String requestId) {
        return queryService.getRequest(requestId);
    }

    @PostMapping
    @PreAuthorize(RoleConstants.IS_EXTERNAL_RENTER)
    @ResponseStatus(HttpStatus.CREATED)
    public RentalRequestResponse submitRequest(@Valid @RequestBody CreateRentalRequestRequest request) {
        return requestService.submitRequest(request);
    }

    /** The body is optional. */
    @PostMapping("/{requestId}/cancel")
    @PreAuthorize(RoleConstants.IS_EXTERNAL_RENTER)
    public RentalRequestResponse cancelRequest(@PathVariable String requestId,
                                               @Valid @RequestBody(required = false) CancelRentalRequestRequest request) {
        String reason = null;
        if (request != null) {
            reason = request.getReason();
        }
        return requestService.cancelRequest(requestId, reason);
    }

    @PostMapping("/{requestId}/decision")
    @PreAuthorize(RoleConstants.IS_HOSPITAL_MANAGER)
    public RentalRequestResponse decide(@PathVariable String requestId,
                                        @Valid @RequestBody RentalDecisionRequest request) {
        return decisionService.decide(requestId, request);
    }
}
