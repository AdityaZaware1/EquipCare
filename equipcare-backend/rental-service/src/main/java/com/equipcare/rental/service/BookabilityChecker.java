package com.equipcare.rental.service;

import com.equipcare.rental.constants.RentalConstants;
import com.equipcare.rental.dto.RentalAssetView;
import com.equipcare.rental.entity.CatalogItem;
import com.equipcare.rental.enums.CatalogStatus;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * THE rule "can a renter book this catalog item right now?" (port of isUnitBookable in shared/rental-ui.js).
 *
 * Bookable = published + catalog status AVAILABLE + asset AVAILABLE + not maintenance-blocked
 *            + certified clean + condition EXCELLENT or GOOD.
 * Readiness comes from inventory-service (there is no separate rental maintenance data).
 *
 * Instead of only true/false we return the list of reasons, so the catalog can show WHY an item is not bookable.
 * An empty list means "bookable".
 */
@Component
public class BookabilityChecker {

    /**
     * @param asset           the asset from inventory-service; null when it is not in the rental pool any more
     * @param inventoryOnline false when inventory-service could not be reached (readiness unknown)
     */
    public List<String> findNotBookableReasons(CatalogItem item, RentalAssetView asset, boolean inventoryOnline) {
        List<String> reasons = new ArrayList<>();
        if (!item.isPublished()) {
            reasons.add(RentalConstants.REASON_NOT_PUBLISHED);
        }
        if (item.getCatalogStatus() != CatalogStatus.AVAILABLE) {
            reasons.add(RentalConstants.REASON_CATALOG_STATUS + item.getCatalogStatus());
        }
        if (!inventoryOnline) {
            reasons.add(RentalConstants.REASON_READINESS_UNAVAILABLE);
            return reasons;
        }
        if (asset == null) {
            reasons.add(RentalConstants.REASON_NOT_IN_RENTAL_POOL);
            return reasons;
        }
        addAssetReasons(asset, reasons);
        return reasons;
    }

    /**
     * Phase 6: "is a returned device ready again?" = the same asset rules, WITHOUT the catalog checks
     * (the catalog item is still RETURN_IN_PROGRESS while the return is being finished). Empty list = ready.
     */
    public List<String> findAssetNotReadyReasons(RentalAssetView asset) {
        List<String> reasons = new ArrayList<>();
        if (asset == null) {
            reasons.add(RentalConstants.REASON_NOT_IN_RENTAL_POOL);
            return reasons;
        }
        addAssetReasons(asset, reasons);
        return reasons;
    }

    public boolean isBookable(CatalogItem item, RentalAssetView asset, boolean inventoryOnline) {
        return findNotBookableReasons(item, asset, inventoryOnline).isEmpty();
    }

    private void addAssetReasons(RentalAssetView asset, List<String> reasons) {
        // The catalog status already says RESERVED while a request holds the device, so only mention the
        // asset status when it adds information.
        if (!RentalConstants.ASSET_STATUS_AVAILABLE.equals(asset.getOperationalStatus())
                && !reasons.contains(RentalConstants.REASON_CATALOG_STATUS + asset.getOperationalStatus())) {
            reasons.add(RentalConstants.REASON_ASSET_STATUS + asset.getOperationalStatus());
        }
        if (asset.isMaintenanceBlocked()) {
            reasons.add(RentalConstants.REASON_MAINTENANCE_BLOCKED);
        }
        if (!RentalConstants.SANITIZATION_CERTIFIED_CLEAN.equals(asset.getSanitizationStatus())) {
            reasons.add(RentalConstants.REASON_NOT_CLEAN);
        }
        if (!RentalConstants.RENTABLE_CONDITIONS.contains(asset.getCondition())) {
            reasons.add(RentalConstants.REASON_CONDITION + asset.getCondition());
        }
    }
}
