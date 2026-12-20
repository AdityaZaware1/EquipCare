package com.equipcare.inventory.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.inventory.dto.RentalAssetView;
import com.equipcare.inventory.service.RentalPoolQueryService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Phase 5: rental-pool assets for rental-service and the renter pages (any logged-in user, renters too).
 * The answer has no purchase data (see RentalAssetView).
 */
@RestController
@RequestMapping("/api/inventory/rental-pool/assets")
public class RentalPoolController {

    private final RentalPoolQueryService rentalPoolQueryService;

    public RentalPoolController(RentalPoolQueryService rentalPoolQueryService) {
        this.rentalPoolQueryService = rentalPoolQueryService;
    }

    /** Optional ?hospitalId= limits the list to one hospital. */
    @GetMapping
    @PreAuthorize(RoleConstants.IS_LOGGED_IN)
    public List<RentalAssetView> listRentalPoolAssets(@RequestParam(required = false) String hospitalId) {
        return rentalPoolQueryService.listRentalPoolAssets(hospitalId);
    }

    @GetMapping("/{assetId}")
    @PreAuthorize(RoleConstants.IS_LOGGED_IN)
    public RentalAssetView getRentalPoolAsset(@PathVariable String assetId) {
        return rentalPoolQueryService.getRentalPoolAsset(assetId);
    }
}
