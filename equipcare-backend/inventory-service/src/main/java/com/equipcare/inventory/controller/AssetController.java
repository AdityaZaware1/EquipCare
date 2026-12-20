package com.equipcare.inventory.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.inventory.dto.AssetFilter;
import com.equipcare.inventory.dto.AssetHistoryResponse;
import com.equipcare.inventory.dto.AssetResponse;
import com.equipcare.inventory.dto.ReclassifyRequest;
import com.equipcare.inventory.dto.RegisterAssetsRequest;
import com.equipcare.inventory.dto.RentalStatusRequest;
import com.equipcare.inventory.dto.RetireRequest;
import com.equipcare.inventory.dto.UpdateAssetRequest;
import com.equipcare.inventory.dto.UsageRequest;
import com.equipcare.inventory.service.AssetLifecycleService;
import com.equipcare.inventory.service.AssetQueryService;
import com.equipcare.inventory.service.AssetRegistrationService;
import com.equipcare.inventory.service.AssetUsageService;
import com.equipcare.inventory.service.RentalPoolStatusService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Equipment assets: list, details, history, register, edit, reclassify, retire, and hospital usage.
 * Hospital Managers only see / change assets of their own hospital (checked in the services).
 */
@RestController
@RequestMapping("/api/inventory/assets")
public class AssetController {

    private final AssetQueryService assetQueryService;
    private final AssetRegistrationService assetRegistrationService;
    private final AssetLifecycleService assetLifecycleService;
    private final AssetUsageService assetUsageService;
    private final RentalPoolStatusService rentalPoolStatusService;

    public AssetController(AssetQueryService assetQueryService,
                           AssetRegistrationService assetRegistrationService,
                           AssetLifecycleService assetLifecycleService,
                           AssetUsageService assetUsageService,
                           RentalPoolStatusService rentalPoolStatusService) {
        this.assetQueryService = assetQueryService;
        this.assetRegistrationService = assetRegistrationService;
        this.assetLifecycleService = assetLifecycleService;
        this.assetUsageService = assetUsageService;
        this.rentalPoolStatusService = rentalPoolStatusService;
    }

    /** All filters are optional query values, for example ?hospitalId=CENTRAL&poolType=RENTAL_POOL. */
    @GetMapping
    @PreAuthorize(RoleConstants.IS_ASSET_VIEWER)
    public List<AssetResponse> listAssets(@ModelAttribute AssetFilter filter) {
        return assetQueryService.listAssets(filter);
    }

    @GetMapping("/{assetId}")
    @PreAuthorize(RoleConstants.IS_ASSET_VIEWER)
    public AssetResponse getAsset(@PathVariable String assetId) {
        return assetQueryService.getAsset(assetId);
    }

    @GetMapping("/{assetId}/history")
    @PreAuthorize(RoleConstants.IS_ASSET_VIEWER)
    public List<AssetHistoryResponse> getAssetHistory(@PathVariable String assetId) {
        return assetQueryService.getAssetHistory(assetId);
    }

    @PostMapping("/batch")
    @PreAuthorize(RoleConstants.IS_INVENTORY_MANAGER)
    @ResponseStatus(HttpStatus.CREATED)
    public List<AssetResponse> registerBatch(@Valid @RequestBody RegisterAssetsRequest request) {
        return assetRegistrationService.registerBatch(request);
    }

    @PutMapping("/{assetId}")
    @PreAuthorize(RoleConstants.IS_INVENTORY_MANAGER)
    public AssetResponse updateAsset(@PathVariable String assetId, @Valid @RequestBody UpdateAssetRequest request) {
        return assetLifecycleService.updateAsset(assetId, request);
    }

    @PostMapping("/{assetId}/reclassify")
    @PreAuthorize(RoleConstants.IS_INVENTORY_MANAGER)
    public AssetResponse reclassify(@PathVariable String assetId, @Valid @RequestBody ReclassifyRequest request) {
        return assetLifecycleService.reclassify(assetId, request);
    }

    /** The body is optional: no reason = "End of life". */
    @PostMapping("/{assetId}/retire")
    @PreAuthorize(RoleConstants.IS_INVENTORY_MANAGER)
    public AssetResponse retire(@PathVariable String assetId,
                                @Valid @RequestBody(required = false) RetireRequest request) {
        String reason = null;
        if (request != null) {
            reason = request.getReason();
        }
        return assetLifecycleService.retire(assetId, reason);
    }

    @PostMapping("/{assetId}/usage")
    @PreAuthorize(RoleConstants.IS_HOSPITAL_MANAGER)
    public AssetResponse changeUsage(@PathVariable String assetId, @Valid @RequestBody UsageRequest request) {
        return assetUsageService.changeUsage(assetId, request);
    }

    /** Phase 5: called by rental-service (with the renter's or Hospital Manager's token) to RESERVE / RELEASE. */
    @PostMapping("/{assetId}/rental-status")
    @PreAuthorize(RoleConstants.IS_RENTAL_STATUS_UPDATER)
    public AssetResponse changeRentalStatus(@PathVariable String assetId,
                                            @Valid @RequestBody RentalStatusRequest request) {
        return rentalPoolStatusService.changeRentalStatus(assetId, request);
    }
}
