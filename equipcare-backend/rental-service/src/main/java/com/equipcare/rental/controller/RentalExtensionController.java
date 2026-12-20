package com.equipcare.rental.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.rental.dto.CreateExtensionRequest;
import com.equipcare.rental.dto.ExtensionResponse;
import com.equipcare.rental.dto.RentalDecisionRequest;
import com.equipcare.rental.service.RentalExtensionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Rental extensions: the renter asks or cancels, the owning Hospital Manager decides. */
@RestController
@RequestMapping("/api/rental")
public class RentalExtensionController {

    private final RentalExtensionService extensionService;

    public RentalExtensionController(RentalExtensionService extensionService) {
        this.extensionService = extensionService;
    }

    @GetMapping("/rentals/{rentalId}/extensions")
    @PreAuthorize(RoleConstants.IS_CATALOG_VIEWER)
    public List<ExtensionResponse> listExtensions(@PathVariable String rentalId) {
        return extensionService.listExtensions(rentalId);
    }

    @PostMapping("/rentals/{rentalId}/extensions")
    @PreAuthorize(RoleConstants.IS_EXTERNAL_RENTER)
    @ResponseStatus(HttpStatus.CREATED)
    public ExtensionResponse requestExtension(@PathVariable String rentalId,
                                              @Valid @RequestBody CreateExtensionRequest request) {
        return extensionService.requestExtension(rentalId, request);
    }

    @PostMapping("/extensions/{extensionId}/decision")
    @PreAuthorize(RoleConstants.IS_HOSPITAL_MANAGER)
    public ExtensionResponse decide(@PathVariable String extensionId,
                                    @Valid @RequestBody RentalDecisionRequest request) {
        return extensionService.decide(extensionId, request);
    }

    @PostMapping("/extensions/{extensionId}/cancel")
    @PreAuthorize(RoleConstants.IS_EXTERNAL_RENTER)
    public ExtensionResponse cancel(@PathVariable String extensionId) {
        return extensionService.cancel(extensionId);
    }
}
