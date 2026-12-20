package com.equipcare.rental.client;

import com.equipcare.rental.config.FeignConfig;
import com.equipcare.rental.dto.AssetStatusSummary;
import com.equipcare.rental.dto.RentalAssetView;
import com.equipcare.rental.dto.RentalStatusChangeRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * Calls inventory-service (it owns the assets and their readiness). Address: looked up in Eureka by the service name (Phase 8).
 * The caller's login token is forwarded automatically (see FeignConfig).
 * Always used through InventoryGateway, which turns failures into clear errors.
 */
@FeignClient(name = "inventory-service", configuration = FeignConfig.class)
public interface InventoryServiceClient {

    /** hospitalId may be null = every hospital. */
    @GetMapping("/api/inventory/rental-pool/assets")
    List<RentalAssetView> listRentalPoolAssets(@RequestParam(value = "hospitalId", required = false) String hospitalId);

    @GetMapping("/api/inventory/rental-pool/assets/{assetId}")
    RentalAssetView getRentalPoolAsset(@PathVariable("assetId") String assetId);

    @PostMapping("/api/inventory/assets/{assetId}/rental-status")
    AssetStatusSummary changeRentalStatus(@PathVariable("assetId") String assetId,
                                          @RequestBody RentalStatusChangeRequest request);
}
