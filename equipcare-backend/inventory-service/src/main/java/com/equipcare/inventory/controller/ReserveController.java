package com.equipcare.inventory.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.inventory.dto.ReserveRequest;
import com.equipcare.inventory.dto.ReserveResponse;
import com.equipcare.inventory.service.ReserveService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Hospital reserve rules with live evaluation.
 * Inventory Manager and Group Admin read all; a Hospital Manager reads only their own; only the Inventory Manager changes.
 */
@RestController
@RequestMapping("/api/inventory/reserves")
public class ReserveController {

    private final ReserveService reserveService;

    public ReserveController(ReserveService reserveService) {
        this.reserveService = reserveService;
    }

    @GetMapping
    @PreAuthorize(RoleConstants.IS_INVENTORY_MANAGER_ADMIN_OR_HOSPITAL_MANAGER)
    public List<ReserveResponse> listReserves(@RequestParam(required = false) String hospitalId) {
        return reserveService.listReserves(hospitalId);
    }

    @PostMapping
    @PreAuthorize(RoleConstants.IS_INVENTORY_MANAGER)
    @ResponseStatus(HttpStatus.CREATED)
    public ReserveResponse createReserve(@Valid @RequestBody ReserveRequest request) {
        return reserveService.createReserve(request);
    }

    @PutMapping("/{reserveId}")
    @PreAuthorize(RoleConstants.IS_INVENTORY_MANAGER)
    public ReserveResponse updateReserve(@PathVariable String reserveId, @Valid @RequestBody ReserveRequest request) {
        return reserveService.updateReserve(reserveId, request);
    }
}
