package com.equipcare.inventory.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.inventory.dto.AllocationResponse;
import com.equipcare.inventory.dto.ReasonRequest;
import com.equipcare.inventory.enums.AllocationStatus;
import com.equipcare.inventory.service.AllocationService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Allocations made by the Inventory Manager: list and cancel (only before dispatch).
 */
@RestController
@RequestMapping("/api/inventory/allocations")
public class AllocationController {

    private final AllocationService allocationService;

    public AllocationController(AllocationService allocationService) {
        this.allocationService = allocationService;
    }

    @GetMapping
    @PreAuthorize(RoleConstants.IS_INVENTORY_MANAGER_OR_GROUP_ADMIN)
    public List<AllocationResponse> listAllocations(@RequestParam(required = false) AllocationStatus status) {
        return allocationService.listAllocations(status);
    }

    /** The body { reason } is optional. */
    @PostMapping("/{allocationId}/cancel")
    @PreAuthorize(RoleConstants.IS_INVENTORY_MANAGER)
    public AllocationResponse cancelAllocation(@PathVariable String allocationId,
                                               @Valid @RequestBody(required = false) ReasonRequest body) {
        return allocationService.cancelAllocation(allocationId, body == null ? null : body.getReason());
    }
}
