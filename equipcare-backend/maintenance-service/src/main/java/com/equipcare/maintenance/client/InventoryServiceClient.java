package com.equipcare.maintenance.client;

import com.equipcare.maintenance.config.FeignConfig;
import com.equipcare.maintenance.dto.AssetSummary;
import com.equipcare.maintenance.dto.ExpenseRequest;
import com.equipcare.maintenance.dto.ReadinessSummary;
import com.equipcare.maintenance.dto.RentalPoolAssetSummary;
import com.equipcare.maintenance.dto.ReadinessUpdateRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/**
 * Calls inventory-service (it owns the assets and their readiness). Address: looked up in Eureka by the service name (Phase 8).
 * The caller's login token is forwarded automatically (see FeignConfig).
 * Always used through InventoryGateway, which turns failures into clear errors.
 */
@FeignClient(name = "inventory-service", configuration = FeignConfig.class)
public interface InventoryServiceClient {

    @GetMapping("/api/inventory/assets/{assetId}")
    AssetSummary getAsset(@PathVariable("assetId") String assetId);

    /** Phase 6: the rental-pool view, which renters may read (they may not read the full asset). */
    @GetMapping("/api/inventory/rental-pool/assets/{assetId}")
    RentalPoolAssetSummary getRentalPoolAsset(@PathVariable("assetId") String assetId);

    @PostMapping("/api/inventory/assets/{assetId}/readiness")
    AssetSummary updateReadiness(@PathVariable("assetId") String assetId, @RequestBody ReadinessUpdateRequest request);

    @PostMapping("/api/inventory/expenses")
    void recordExpense(@RequestBody ExpenseRequest request);

    /** Full AssetResponse objects, kept as maps so React gets every field unchanged. */
    @GetMapping("/api/inventory/readiness")
    List<Map<String, Object>> listReadiness(@RequestParam("filter") String filter);

    @GetMapping("/api/inventory/readiness/summary")
    ReadinessSummary getReadinessSummary();
}
