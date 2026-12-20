package com.equipcare.inventory.service;

import com.equipcare.inventory.dto.AutoTicketItem;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.enums.AssetEventType;
import com.equipcare.inventory.enums.AutoTicketKind;
import com.equipcare.inventory.enums.CalibrationStatus;
import com.equipcare.inventory.enums.OperationalStatus;
import com.equipcare.inventory.repository.EquipmentAssetRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Phase 7: the database part of the ASSET_SCHEDULE_CHECK job (the job itself is AssetScheduleCheckJob).
 *   1. refreshCalibrationStatuses: VALID -> DUE_SOON inside the warning window, any status -> EXPIRED after the
 *      due date. Only a real change is saved, recomputed with THE status rule and written to the asset history.
 *   2. collectTicketItems: preventive maintenance due (on or before today) and expired calibration.
 */
@Service
public class AssetScheduleService {

    /** Gone assets are never checked. */
    private static final List<OperationalStatus> INACTIVE_STATUSES = List.of(OperationalStatus.RETIRED, OperationalStatus.LOST);

    private final EquipmentAssetRepository assetRepository;
    private final AssetReadinessService readinessService;
    private final AssetHistoryRecorder historyRecorder;
    private final Clock clock;

    public AssetScheduleService(EquipmentAssetRepository assetRepository,
                                AssetReadinessService readinessService,
                                AssetHistoryRecorder historyRecorder,
                                Clock clock) {
        this.assetRepository = assetRepository;
        this.readinessService = readinessService;
        this.historyRecorder = historyRecorder;
        this.clock = clock;
    }

    /** All assets that are not retired or lost. */
    @Transactional(readOnly = true)
    public List<EquipmentAsset> findActiveAssets() {
        List<EquipmentAsset> activeAssets = new ArrayList<>();
        for (EquipmentAsset asset : assetRepository.findAllByOrderByAssetIdAsc()) {
            if (!INACTIVE_STATUSES.contains(asset.getOperationalStatus())) {
                activeAssets.add(asset);
            }
        }
        return activeAssets;
    }

    /** Returns one text per changed asset, for example "EQ-VNT-000013: VALID -> EXPIRED". */
    @Transactional
    public List<String> refreshCalibrationStatuses(int warningDays) {
        LocalDate today = LocalDate.now(clock);
        List<String> changes = new ArrayList<>();
        for (EquipmentAsset asset : findActiveAssets()) {
            CalibrationStatus oldStatus = asset.getCalibrationStatus();
            CalibrationStatus newStatus = decideCalibrationStatus(asset, today, warningDays);
            if (newStatus == oldStatus) {
                continue;
            }
            asset.setCalibrationStatus(newStatus);
            readinessService.recomputeOperationalStatus(asset);
            asset.setUpdatedAt(LocalDateTime.now(clock));
            assetRepository.save(asset);
            String change = asset.getAssetId() + ": " + oldStatus + " -> " + newStatus;
            historyRecorder.recordAtCurrentLocation(asset, AssetEventType.CALIBRATION_STATUS_CHANGED, null,
                    "Scheduler: calibration " + oldStatus + " -> " + newStatus + " (due " + asset.getNextCalibrationDate() + ")");
            changes.add(change);
        }
        return changes;
    }

    /** Preventive maintenance due and expired calibration, for the automatic tickets in maintenance-service. */
    @Transactional(readOnly = true)
    public List<AutoTicketItem> collectTicketItems() {
        LocalDate today = LocalDate.now(clock);
        List<AutoTicketItem> items = new ArrayList<>();
        for (EquipmentAsset asset : findActiveAssets()) {
            LocalDate nextMaintenanceDate = asset.getNextMaintenanceDate();
            boolean maintenanceDue = asset.isMaintenanceRequired() && nextMaintenanceDate != null
                    && !nextMaintenanceDate.isAfter(today);
            if (maintenanceDue) {
                items.add(buildItem(asset, AutoTicketKind.PREVENTIVE_MAINTENANCE, nextMaintenanceDate,
                        "Planned maintenance was due on " + nextMaintenanceDate));
            }
            if (asset.isCalibrationRequired() && asset.getCalibrationStatus() == CalibrationStatus.EXPIRED) {
                items.add(buildItem(asset, AutoTicketKind.CALIBRATION, asset.getNextCalibrationDate(),
                        "Calibration expired on " + asset.getNextCalibrationDate()));
            }
        }
        return items;
    }

    /**
     * Past the due date -> EXPIRED. Inside the warning window -> DUE_SOON, but only from VALID
     * (a PENDING calibration was never done, so it must not become "still valid"). Otherwise unchanged.
     */
    private CalibrationStatus decideCalibrationStatus(EquipmentAsset asset, LocalDate today, int warningDays) {
        CalibrationStatus currentStatus = asset.getCalibrationStatus();
        LocalDate dueDate = asset.getNextCalibrationDate();
        if (!asset.isCalibrationRequired() || dueDate == null) {
            return currentStatus;
        }
        if (dueDate.isBefore(today)) {
            return CalibrationStatus.EXPIRED;
        }
        boolean insideWarningWindow = !dueDate.isAfter(today.plusDays(warningDays));
        if (insideWarningWindow && currentStatus == CalibrationStatus.VALID) {
            return CalibrationStatus.DUE_SOON;
        }
        return currentStatus;
    }

    private AutoTicketItem buildItem(EquipmentAsset asset, AutoTicketKind kind, LocalDate dueDate, String reason) {
        return AutoTicketItem.builder()
                .assetId(asset.getAssetId())
                .hospitalId(asset.getCurrentHospitalId())
                .jobKind(kind)
                .dueDate(dueDate)
                .reason(reason)
                .equipmentName(asset.getModel().getEquipmentName())
                .serialNumber(asset.getSerialNumber())
                .build();
    }
}
