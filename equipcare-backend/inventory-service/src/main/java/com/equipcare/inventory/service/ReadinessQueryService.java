package com.equipcare.inventory.service;

import com.equipcare.inventory.dto.AssetResponse;
import com.equipcare.inventory.dto.ReadinessSummaryResponse;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.enums.InspectionStatus;
import com.equipcare.inventory.enums.MaintenanceStatus;
import com.equipcare.inventory.enums.OperationalStatus;
import com.equipcare.inventory.enums.ReadinessFilter;
import com.equipcare.inventory.enums.SanitizationStatus;
import com.equipcare.inventory.repository.EquipmentAssetRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * The readiness screen: which assets are blocked, due for maintenance / calibration / inspection,
 * quarantined or waiting for sanitization (port of inventory-manager/readiness.js).
 * Retired and lost assets are never shown.
 */
@Service
public class ReadinessQueryService {

    private static final List<OperationalStatus> HIDDEN_STATUSES = List.of(
            OperationalStatus.RETIRED,
            OperationalStatus.LOST
    );

    private final EquipmentAssetRepository assetRepository;
    private final AssetReadinessRules readinessRules;
    private final AssetQueryService assetQueryService;
    private final OrgLookupService orgLookupService;

    public ReadinessQueryService(EquipmentAssetRepository assetRepository,
                                 AssetReadinessRules readinessRules,
                                 AssetQueryService assetQueryService,
                                 OrgLookupService orgLookupService) {
        this.assetRepository = assetRepository;
        this.readinessRules = readinessRules;
        this.assetQueryService = assetQueryService;
        this.orgLookupService = orgLookupService;
    }

    /** filter = null means every asset that is not retired or lost. */
    @Transactional(readOnly = true)
    public List<AssetResponse> listAssets(ReadinessFilter filter) {
        int warningDays = orgLookupService.getCalibrationWarningDays();
        List<EquipmentAsset> matchingAssets = new ArrayList<>();
        for (EquipmentAsset asset : loadVisibleAssets()) {
            if (filter == null || matches(asset, filter, warningDays)) {
                matchingAssets.add(asset);
            }
        }
        return assetQueryService.toResponses(matchingAssets);
    }

    @Transactional(readOnly = true)
    public ReadinessSummaryResponse getSummary() {
        int warningDays = orgLookupService.getCalibrationWarningDays();
        List<EquipmentAsset> assets = loadVisibleAssets();
        return ReadinessSummaryResponse.builder()
                .blocked(count(assets, ReadinessFilter.BLOCKED, warningDays))
                .maintenanceDue(count(assets, ReadinessFilter.MAINTENANCE_DUE, warningDays))
                .calibrationOverdue(count(assets, ReadinessFilter.CALIBRATION_OVERDUE, warningDays))
                .calibrationDueSoon(count(assets, ReadinessFilter.CALIBRATION_DUE_SOON, warningDays))
                .inspectionPending(count(assets, ReadinessFilter.INSPECTION_PENDING, warningDays))
                .quarantined(count(assets, ReadinessFilter.QUARANTINED, warningDays))
                .sanitizationPending(count(assets, ReadinessFilter.SANITIZATION_PENDING, warningDays))
                .cleared(count(assets, ReadinessFilter.CLEARED, warningDays))
                .build();
    }

    private List<EquipmentAsset> loadVisibleAssets() {
        List<EquipmentAsset> visibleAssets = new ArrayList<>();
        for (EquipmentAsset asset : assetRepository.findAllByOrderByAssetIdAsc()) {
            if (!HIDDEN_STATUSES.contains(asset.getOperationalStatus())) {
                visibleAssets.add(asset);
            }
        }
        return visibleAssets;
    }

    private long count(List<EquipmentAsset> assets, ReadinessFilter filter, int warningDays) {
        long total = 0;
        for (EquipmentAsset asset : assets) {
            if (matches(asset, filter, warningDays)) {
                total++;
            }
        }
        return total;
    }

    /** One rule per filter value. */
    private boolean matches(EquipmentAsset asset, ReadinessFilter filter, int warningDays) {
        return switch (filter) {
            case BLOCKED -> readinessRules.isMaintenanceBlocked(asset);
            case MAINTENANCE_DUE -> isMaintenanceDue(asset);
            case CALIBRATION_OVERDUE -> readinessRules.isCalibrationExpired(asset);
            case CALIBRATION_DUE_SOON -> readinessRules.isCalibrationDueSoon(asset, warningDays);
            case INSPECTION_PENDING -> isInspectionPending(asset);
            case QUARANTINED -> asset.getOperationalStatus() == OperationalStatus.QUARANTINED;
            case SANITIZATION_PENDING -> isSanitizationPending(asset);
            case CLEARED -> !readinessRules.isMaintenanceBlocked(asset);
        };
    }

    /** Under maintenance, maintenance not cleared, or the next maintenance date is today or earlier. */
    private boolean isMaintenanceDue(EquipmentAsset asset) {
        if (asset.getOperationalStatus() == OperationalStatus.MAINTENANCE) {
            return true;
        }
        if (!asset.isMaintenanceRequired()) {
            return false;
        }
        if (asset.getMaintenanceStatus() != MaintenanceStatus.CLEARED) {
            return true;
        }
        LocalDate nextMaintenanceDate = asset.getNextMaintenanceDate();
        return nextMaintenanceDate != null && !nextMaintenanceDate.isAfter(readinessRules.today());
    }

    /** Inspection required and not PASSED (pending or failed). */
    private boolean isInspectionPending(EquipmentAsset asset) {
        return asset.isInspectionRequired() && asset.getInspectionStatus() != InspectionStatus.PASSED;
    }

    private boolean isSanitizationPending(EquipmentAsset asset) {
        return asset.getOperationalStatus() == OperationalStatus.SANITIZATION_PENDING
                || asset.getSanitizationStatus() != SanitizationStatus.CERTIFIED_CLEAN;
    }
}
