package com.equipcare.inventory.service;

import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.dto.RentalAssetView;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.enums.OperationalStatus;
import com.equipcare.inventory.enums.PoolType;
import com.equipcare.inventory.mapper.RentalAssetMapper;
import com.equipcare.inventory.repository.EquipmentAssetRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Phase 5: read the rental-pool assets for rental-service and the renter pages.
 * Any logged-in user may read them (renters too), so the answer has no purchase data.
 */
@Service
public class RentalPoolQueryService {

    /** Gone devices are never offered for rent. */
    private static final List<OperationalStatus> HIDDEN_STATUSES = List.of(
            OperationalStatus.RETIRED,
            OperationalStatus.LOST
    );

    private final EquipmentAssetRepository assetRepository;
    private final AssetReadinessRules readinessRules;

    public RentalPoolQueryService(EquipmentAssetRepository assetRepository, AssetReadinessRules readinessRules) {
        this.assetRepository = assetRepository;
        this.readinessRules = readinessRules;
    }

    /** All RENTAL_POOL assets (optionally of one hospital), without RETIRED / LOST ones. */
    @Transactional(readOnly = true)
    public List<RentalAssetView> listRentalPoolAssets(String hospitalId) {
        List<EquipmentAsset> assets;
        if (hospitalId == null || hospitalId.isBlank()) {
            assets = assetRepository.findByPoolTypeOrderByAssetIdAsc(PoolType.RENTAL_POOL);
        } else {
            assets = assetRepository.findByPoolTypeAndCurrentHospitalIdOrderByAssetIdAsc(
                    PoolType.RENTAL_POOL, hospitalId.trim());
        }

        List<RentalAssetView> views = new ArrayList<>();
        for (EquipmentAsset asset : assets) {
            if (!HIDDEN_STATUSES.contains(asset.getOperationalStatus())) {
                views.add(toView(asset));
            }
        }
        return views;
    }

    /** One rental-pool asset; 404 when it does not exist or is not in the rental pool. */
    @Transactional(readOnly = true)
    public RentalAssetView getRentalPoolAsset(String assetId) {
        EquipmentAsset asset = assetRepository.findById(assetId)
                .orElseThrow(() -> new ResourceNotFoundException("Asset", assetId));
        if (asset.getPoolType() != PoolType.RENTAL_POOL) {
            throw new ResourceNotFoundException(InventoryConstants.RENTAL_POOL_ASSET_RESOURCE, assetId);
        }
        return toView(asset);
    }

    private RentalAssetView toView(EquipmentAsset asset) {
        return RentalAssetMapper.toRentalAssetView(asset, readinessRules.isMaintenanceBlocked(asset));
    }
}
