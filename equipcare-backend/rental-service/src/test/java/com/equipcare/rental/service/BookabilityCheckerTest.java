package com.equipcare.rental.service;

import com.equipcare.rental.dto.RentalAssetView;
import com.equipcare.rental.entity.CatalogItem;
import com.equipcare.rental.enums.CatalogStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Unit tests (no Spring, no database) for THE "can a renter book this?" rule. */
class BookabilityCheckerTest {

    private final BookabilityChecker checker = new BookabilityChecker();

    @Test
    void publishedAvailableAndReadyItemIsBookable() {
        assertThat(checker.findNotBookableReasons(publishedItem(), readyAsset(), true)).isEmpty();
        assertThat(checker.isBookable(publishedItem(), readyAsset(), true)).isTrue();
    }

    @Test
    void unpublishedItemIsNotBookable() {
        CatalogItem item = publishedItem();
        item.setPublished(false);
        assertThat(checker.findNotBookableReasons(item, readyAsset(), true)).containsExactly("Not published");
    }

    @Test
    void reservedItemIsNotBookableAndAssetStatusIsNotRepeated() {
        CatalogItem item = publishedItem();
        item.setCatalogStatus(CatalogStatus.RESERVED);
        RentalAssetView asset = readyAsset();
        asset.setOperationalStatus("RESERVED");
        assertThat(checker.findNotBookableReasons(item, asset, true)).containsExactly("Currently RESERVED");
    }

    @Test
    void inventoryDownMeansReadinessUnknown() {
        assertThat(checker.findNotBookableReasons(publishedItem(), null, false))
                .containsExactly("Readiness check unavailable");
    }

    @Test
    void assetMissingFromRentalPoolIsNotBookable() {
        assertThat(checker.findNotBookableReasons(publishedItem(), null, true))
                .containsExactly("Equipment is no longer in the rental pool");
    }

    @Test
    void notCleanBlockedAndDamagedAssetGivesEveryReason() {
        RentalAssetView asset = readyAsset();
        asset.setOperationalStatus("SANITIZATION_PENDING");
        asset.setMaintenanceBlocked(true);
        asset.setSanitizationStatus("PENDING_SANITIZATION");
        asset.setCondition("NEEDS_REPAIR");
        assertThat(checker.findNotBookableReasons(publishedItem(), asset, true)).containsExactly(
                "Equipment status is SANITIZATION_PENDING",
                "Maintenance, calibration or inspection not cleared",
                "Not certified clean",
                "Condition is NEEDS_REPAIR");
    }

    @Test
    void excellentConditionIsBookable() {
        RentalAssetView asset = readyAsset();
        asset.setCondition("EXCELLENT");
        assertThat(checker.isBookable(publishedItem(), asset, true)).isTrue();
    }

    private CatalogItem publishedItem() {
        CatalogItem item = new CatalogItem();
        item.setCatalogItemId("RC-TEST");
        item.setAssetId("EQ-TEST-1");
        item.setPublished(true);
        item.setCatalogStatus(CatalogStatus.AVAILABLE);
        return item;
    }

    private RentalAssetView readyAsset() {
        return RentalAssetView.builder()
                .assetId("EQ-TEST-1")
                .operationalStatus("AVAILABLE")
                .maintenanceBlocked(false)
                .sanitizationStatus("CERTIFIED_CLEAN")
                .condition("GOOD")
                .build();
    }
}
