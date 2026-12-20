package com.equipcare.inventory.service;

import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.dto.DashboardAlert;
import com.equipcare.inventory.dto.HospitalAssetCount;
import com.equipcare.inventory.dto.InventorySummaryResponse;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.entity.HospitalReserve;
import com.equipcare.inventory.enums.AlertSeverity;
import com.equipcare.inventory.enums.OperationalStatus;
import com.equipcare.inventory.enums.PoolType;
import com.equipcare.inventory.enums.RecordStatus;
import com.equipcare.inventory.repository.EquipmentAssetRepository;
import com.equipcare.inventory.repository.HospitalReserveRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Numbers and alerts for the inventory dashboards.
 * The alerts are the inventory part of Engine.getDashboardAlerts (shared/core.js):
 * calibration overdue / due soon, quarantined assets, and reserves below their minimum.
 * Request and transfer numbers / alerts (Phase 3) are added by SharingDashboardService.
 */
@Service
public class InventoryDashboardService {

    /** Retired and lost assets are not counted as stock. */
    private static final List<OperationalStatus> GONE_STATUSES = List.of(
            OperationalStatus.RETIRED,
            OperationalStatus.LOST
    );

    private final EquipmentAssetRepository assetRepository;
    private final HospitalReserveRepository reserveRepository;
    private final HospitalAccessGuard hospitalAccessGuard;
    private final AssetReadinessRules readinessRules;
    private final ReserveEvaluator reserveEvaluator;
    private final OrgLookupService orgLookupService;
    private final SharingDashboardService sharingDashboardService;

    public InventoryDashboardService(EquipmentAssetRepository assetRepository,
                                     HospitalReserveRepository reserveRepository,
                                     HospitalAccessGuard hospitalAccessGuard,
                                     AssetReadinessRules readinessRules,
                                     ReserveEvaluator reserveEvaluator,
                                     OrgLookupService orgLookupService,
                                     SharingDashboardService sharingDashboardService) {
        this.assetRepository = assetRepository;
        this.reserveRepository = reserveRepository;
        this.hospitalAccessGuard = hospitalAccessGuard;
        this.readinessRules = readinessRules;
        this.reserveEvaluator = reserveEvaluator;
        this.orgLookupService = orgLookupService;
        this.sharingDashboardService = sharingDashboardService;
    }

    /** hospitalId: null = everything, "CENTRAL" = central warehouse, else one hospital (forced for HM). */
    @Transactional(readOnly = true)
    public InventorySummaryResponse getSummary(String requestedHospitalId) {
        String hospitalId = hospitalAccessGuard.resolveHospitalFilter(emptyToNull(requestedHospitalId));
        boolean forHospitalManager = hospitalAccessGuard.isHospitalManager();
        List<EquipmentAsset> assets = loadAssets(hospitalId);
        List<HospitalReserve> activeReserves = loadActiveReserves(hospitalId);

        InventorySummaryResponse summary = countAssets(assets);
        List<DashboardAlert> alerts = buildAssetAlerts(assets, forHospitalManager);

        long reserveViolationCount = 0;
        for (HospitalReserve reserve : activeReserves) {
            ReserveEvaluation evaluation = reserveEvaluator.evaluate(reserve, assets);
            if (evaluation.isViolated()) {
                reserveViolationCount++;
                alerts.add(buildReserveAlert(reserve, evaluation, forHospitalManager));
            }
        }

        summary.setReserveViolationCount(reserveViolationCount);
        sharingDashboardService.addSharingNumbers(summary, alerts, hospitalId, forHospitalManager);
        summary.setAlerts(alerts);
        return summary;
    }

    /** Fills totals, the status / pool / hospital breakdowns and the blocked count. */
    private InventorySummaryResponse countAssets(List<EquipmentAsset> assets) {
        Map<String, Long> byOperationalStatus = createZeroCounts(OperationalStatus.values());
        Map<String, Long> byPoolType = createZeroCounts(PoolType.values());
        // TreeMap keeps hospitals sorted (HOSP-001, HOSP-002 ...). Central warehouse is counted separately.
        Map<String, Long> byHospitalId = new TreeMap<>();
        long centralCount = 0;
        long totalAssets = 0;
        long maintenanceBlockedCount = 0;

        for (EquipmentAsset asset : assets) {
            addOne(byOperationalStatus, asset.getOperationalStatus().name());
            if (GONE_STATUSES.contains(asset.getOperationalStatus())) {
                continue;
            }
            totalAssets++;
            addOne(byPoolType, asset.getPoolType().name());
            if (asset.getCurrentHospitalId() == null) {
                centralCount++;
            } else {
                addOne(byHospitalId, asset.getCurrentHospitalId());
            }
            if (readinessRules.isMaintenanceBlocked(asset)) {
                maintenanceBlockedCount++;
            }
        }

        return InventorySummaryResponse.builder()
                .totalAssets(totalAssets)
                .byOperationalStatus(byOperationalStatus)
                .byPoolType(byPoolType)
                .byHospital(toHospitalCounts(byHospitalId, centralCount))
                .maintenanceBlockedCount(maintenanceBlockedCount)
                .build();
    }

    /** Calibration overdue / due soon and quarantined alerts (retired and lost assets are skipped). */
    private List<DashboardAlert> buildAssetAlerts(List<EquipmentAsset> assets, boolean forHospitalManager) {
        int warningDays = orgLookupService.getCalibrationWarningDays();
        String linkPath = InventoryConstants.LINK_INVENTORY_EQUIPMENT;
        if (forHospitalManager) {
            linkPath = InventoryConstants.LINK_HOSPITAL_INVENTORY;
        }

        List<DashboardAlert> alerts = new ArrayList<>();
        for (EquipmentAsset asset : assets) {
            if (GONE_STATUSES.contains(asset.getOperationalStatus())) {
                continue;
            }
            String assetId = asset.getAssetId();
            if (readinessRules.isCalibrationExpired(asset)) {
                alerts.add(new DashboardAlert(AlertSeverity.URGENT, "Calibration overdue",
                        assetId + " (" + asset.getModel().getEquipmentName() + ") at " + placeOf(asset), linkPath));
            } else if (readinessRules.isCalibrationDueSoon(asset, warningDays)) {
                alerts.add(new DashboardAlert(AlertSeverity.WARNING, "Calibration due soon",
                        assetId + " due " + asset.getNextCalibrationDate(), linkPath));
            }
            if (asset.getOperationalStatus() == OperationalStatus.QUARANTINED) {
                alerts.add(new DashboardAlert(AlertSeverity.URGENT, "Asset quarantined",
                        assetId + " (" + asset.getModel().getEquipmentName() + ") at " + placeOf(asset), linkPath));
            }
        }
        return alerts;
    }

    private DashboardAlert buildReserveAlert(HospitalReserve reserve,
                                             ReserveEvaluation evaluation,
                                             boolean forHospitalManager) {
        String linkPath = InventoryConstants.LINK_INVENTORY_RESERVES;
        if (forHospitalManager) {
            linkPath = InventoryConstants.LINK_HOSPITAL_RESERVES;
        }
        String detail = reserve.getHospitalId() + " - " + reserve.getCategory().getCategoryName() + ": "
                + evaluation.getUsableCount() + " usable, minimum " + evaluation.getRequiredMinimum();
        return new DashboardAlert(AlertSeverity.URGENT, "Reserve below minimum", detail, linkPath);
    }

    /** null = all assets, "CENTRAL" = central warehouse, anything else = that hospital. */
    private List<EquipmentAsset> loadAssets(String hospitalId) {
        if (hospitalId == null) {
            return assetRepository.findAllByOrderByAssetIdAsc();
        }
        if (InventoryConstants.CENTRAL_WAREHOUSE_FILTER.equalsIgnoreCase(hospitalId)) {
            return assetRepository.findByCurrentHospitalIdIsNullOrderByAssetIdAsc();
        }
        return assetRepository.findByCurrentHospitalIdOrderByAssetIdAsc(hospitalId);
    }

    /** Reserve rules only exist for hospitals, so the central warehouse view has none. */
    private List<HospitalReserve> loadActiveReserves(String hospitalId) {
        if (hospitalId == null) {
            return reserveRepository.findByStatusOrderByReserveIdAsc(RecordStatus.ACTIVE);
        }
        if (InventoryConstants.CENTRAL_WAREHOUSE_FILTER.equalsIgnoreCase(hospitalId)) {
            return new ArrayList<>();
        }
        return reserveRepository.findByHospitalIdAndStatusOrderByReserveIdAsc(hospitalId, RecordStatus.ACTIVE);
    }

    /** Hospitals first (sorted by id), then the central warehouse as hospitalId = null. */
    private List<HospitalAssetCount> toHospitalCounts(Map<String, Long> byHospitalId, long centralCount) {
        List<HospitalAssetCount> hospitalCounts = new ArrayList<>();
        for (Map.Entry<String, Long> entry : byHospitalId.entrySet()) {
            hospitalCounts.add(new HospitalAssetCount(entry.getKey(), entry.getValue()));
        }
        if (centralCount > 0) {
            hospitalCounts.add(new HospitalAssetCount(null, centralCount));
        }
        return hospitalCounts;
    }

    /** A map with every enum value as a key and 0 as the count, in the enum's order. */
    private Map<String, Long> createZeroCounts(Enum<?>[] values) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (Enum<?> value : values) {
            counts.put(value.name(), 0L);
        }
        return counts;
    }

    private void addOne(Map<String, Long> counts, String key) {
        Long oldCount = counts.getOrDefault(key, 0L);
        counts.put(key, oldCount + 1);
    }

    private String placeOf(EquipmentAsset asset) {
        if (asset.getCurrentHospitalId() == null) {
            return "Central warehouse";
        }
        return asset.getCurrentHospitalId();
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
