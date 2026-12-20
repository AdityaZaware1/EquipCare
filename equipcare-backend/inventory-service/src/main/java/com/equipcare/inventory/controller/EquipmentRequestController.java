package com.equipcare.inventory.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.inventory.dto.CreateRequestRequest;
import com.equipcare.inventory.dto.DecisionRequest;
import com.equipcare.inventory.dto.EligibleStockResponse;
import com.equipcare.inventory.dto.ReasonRequest;
import com.equipcare.inventory.dto.RequestResponse;
import com.equipcare.inventory.enums.RequestPriority;
import com.equipcare.inventory.enums.RequestStatus;
import com.equipcare.inventory.service.EligibleStockService;
import com.equipcare.inventory.service.EquipmentRequestService;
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

/**
 * Equipment requests: Hospital Managers ask and cancel; the Inventory Manager finds stock and decides.
 * Hospital Managers only see their own hospital's requests (checked in the service).
 */
@RestController
@RequestMapping("/api/inventory/requests")
public class EquipmentRequestController {

    private final EquipmentRequestService requestService;
    private final EligibleStockService eligibleStockService;

    public EquipmentRequestController(EquipmentRequestService requestService,
                                      EligibleStockService eligibleStockService) {
        this.requestService = requestService;
        this.eligibleStockService = eligibleStockService;
    }

    /** All filters are optional, for example ?status=PENDING&priority=URGENT. */
    @GetMapping
    @PreAuthorize(RoleConstants.IS_INVENTORY_MANAGER_ADMIN_OR_HOSPITAL_MANAGER)
    public List<RequestResponse> listRequests(@RequestParam(required = false) RequestStatus status,
                                              @RequestParam(required = false) String hospitalId,
                                              @RequestParam(required = false) RequestPriority priority) {
        return requestService.listRequests(status, hospitalId, priority);
    }

    @GetMapping("/{requestId}")
    @PreAuthorize(RoleConstants.IS_INVENTORY_MANAGER_ADMIN_OR_HOSPITAL_MANAGER)
    public RequestResponse getRequest(@PathVariable String requestId) {
        return requestService.getRequest(requestId);
    }

    @PostMapping
    @PreAuthorize(RoleConstants.IS_HOSPITAL_MANAGER)
    @ResponseStatus(HttpStatus.CREATED)
    public RequestResponse createRequest(@Valid @RequestBody CreateRequestRequest request) {
        return requestService.createRequest(request);
    }

    /** The body { reason } is optional. */
    @PostMapping("/{requestId}/cancel")
    @PreAuthorize(RoleConstants.IS_HOSPITAL_MANAGER)
    public RequestResponse cancelRequest(@PathVariable String requestId,
                                         @Valid @RequestBody(required = false) ReasonRequest body) {
        return requestService.cancelRequest(requestId, body == null ? null : body.getReason());
    }

    @GetMapping("/{requestId}/eligible-stock")
    @PreAuthorize(RoleConstants.IS_INVENTORY_MANAGER)
    public EligibleStockResponse getEligibleStock(@PathVariable String requestId) {
        return eligibleStockService.findEligibleStock(requestId);
    }

    @PostMapping("/{requestId}/decision")
    @PreAuthorize(RoleConstants.IS_INVENTORY_MANAGER)
    public RequestResponse decide(@PathVariable String requestId, @Valid @RequestBody DecisionRequest decision) {
        return requestService.decide(requestId, decision);
    }
}
