package com.equipcare.inventory.service;

import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.entity.Transfer;
import com.equipcare.inventory.enums.AssetCondition;
import com.equipcare.inventory.enums.AssetEventType;
import com.equipcare.inventory.enums.CustodyStatus;
import com.equipcare.inventory.enums.InspectionStatus;
import com.equipcare.inventory.enums.MaintenanceStatus;
import com.equipcare.inventory.enums.OperationalStatus;
import com.equipcare.inventory.repository.EquipmentAssetRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Every status change of an asset during the sharing workflow, in ONE place.
 * Each method changes the asset, saves it and writes the matching history line,
 * so the allocation and transfer services stay short and always behave the same way.
 */
@Component
public class AssetMovementService {

    private final EquipmentAssetRepository assetRepository;
    private final AssetHistoryRecorder historyRecorder;
    private final AssetReadinessService readinessService;
    private final Clock clock;
    private final String quarantineLocation;

    public AssetMovementService(EquipmentAssetRepository assetRepository,
                                AssetHistoryRecorder historyRecorder,
                                AssetReadinessService readinessService,
                                Clock clock,
                                @Value("${app.transfer.quarantine-location}") String quarantineLocation) {
        this.assetRepository = assetRepository;
        this.historyRecorder = historyRecorder;
        this.readinessService = readinessService;
        this.clock = clock;
        this.quarantineLocation = quarantineLocation;
    }

    /** Allocated to a request: RESERVED and linked to the allocation. */
    public void reserve(EquipmentAsset asset, String allocationId, String destinationHospitalId, String notes) {
        String sourceHospitalId = asset.getCurrentHospitalId();
        asset.setOperationalStatus(OperationalStatus.RESERVED);
        asset.setCurrentAllocationId(allocationId);
        save(asset);
        historyRecorder.record(asset.getAssetId(), AssetEventType.ASSET_RESERVED,
                sourceHospitalId, destinationHospitalId, allocationId, notes);
    }

    /**
     * Allocation undone before the asset left: back on the shelf where it is.
     * Normally AVAILABLE, unless a check ran out meanwhile (AssetReadinessService decides).
     */
    public void releaseToAvailable(EquipmentAsset asset, AssetEventType eventType, String referenceId, String notes) {
        asset.setOperationalStatus(OperationalStatus.AVAILABLE);
        readinessService.recomputeOperationalStatus(asset);
        asset.setCurrentAllocationId(null);
        save(asset);
        historyRecorder.recordAtCurrentLocation(asset, eventType, referenceId, notes);
    }

    /** Picked up by logistics: IN_TRANSIT, held by the logistics team. */
    public void startTransit(EquipmentAsset asset, Transfer transfer) {
        asset.setOperationalStatus(OperationalStatus.IN_TRANSIT);
        asset.setCustodyStatus(CustodyStatus.IN_TRANSIT_LOGISTICS);
        save(asset);
        historyRecorder.record(asset.getAssetId(), AssetEventType.TRANSFER_DISPATCHED,
                transfer.getSourceHospitalId(), transfer.getDestinationHospitalId(), transfer.getTransferId(),
                "Dispatched with " + transfer.getVehicleDetails());
    }

    /** Arrived at the hospital dock (status does not change until the hospital confirms). */
    public void recordDelivered(EquipmentAsset asset, Transfer transfer) {
        historyRecorder.record(asset.getAssetId(), AssetEventType.TRANSFER_DELIVERED,
                transfer.getSourceHospitalId(), transfer.getDestinationHospitalId(), transfer.getTransferId(),
                "Delivered, condition " + transfer.getDeliveryCondition());
    }

    /**
     * Hospital confirmed receipt: the asset now belongs to the destination hospital and is AVAILABLE
     * (or blocked, if a check ran out during the trip: AssetReadinessService decides).
     */
    public void receiveAtHospital(EquipmentAsset asset, Transfer transfer, String locationLabel, String notes) {
        asset.setCurrentHospitalId(transfer.getDestinationHospitalId());
        asset.setLocationLabel(locationLabel);
        asset.setCustodyStatus(CustodyStatus.HOSPITAL_CUSTODY);
        asset.setOperationalStatus(OperationalStatus.AVAILABLE);
        readinessService.recomputeOperationalStatus(asset);
        asset.setCurrentAllocationId(null);
        save(asset);
        historyRecorder.record(asset.getAssetId(), AssetEventType.TRANSFER_RECEIVED,
                transfer.getSourceHospitalId(), transfer.getDestinationHospitalId(), transfer.getTransferId(), notes);
    }

    /**
     * Something went wrong after dispatch: the asset goes back to the central warehouse as QUARANTINED,
     * so it is checked before anyone uses it again.
     */
    public void quarantineAtCentral(EquipmentAsset asset, AssetEventType eventType, String referenceId, String notes) {
        String fromHospitalId = asset.getCurrentHospitalId();
        asset.setCurrentHospitalId(null);
        asset.setLocationLabel(quarantineLocation);
        asset.setCustodyStatus(CustodyStatus.CENTRAL_WAREHOUSE);
        asset.setOperationalStatus(OperationalStatus.QUARANTINED);
        asset.setCurrentAllocationId(null);
        save(asset);
        historyRecorder.record(asset.getAssetId(), eventType, fromHospitalId, null, referenceId, notes);
    }

    /**
     * Hospital rejected the delivery as damaged: quarantined at central AND marked for the maintenance team
     * (inspection FAILED, condition DAMAGED, maintenance REQUIRED). Phase 4 picks these up.
     */
    public void quarantineAsDamaged(EquipmentAsset asset, String transferId, String notes) {
        asset.setInspectionStatus(InspectionStatus.FAILED);
        asset.setAssetCondition(AssetCondition.DAMAGED);
        asset.setMaintenanceStatus(MaintenanceStatus.REQUIRED);
        quarantineAtCentral(asset, AssetEventType.TRANSFER_REJECTED, transferId, notes);
    }

    /** Logistics reported the asset LOST: it stays on record but is under investigation. */
    public void markLost(EquipmentAsset asset, String transferId, String notes) {
        asset.setOperationalStatus(OperationalStatus.LOST);
        asset.setCustodyStatus(CustodyStatus.UNDER_INVESTIGATION);
        asset.setCurrentAllocationId(null);
        save(asset);
        historyRecorder.recordAtCurrentLocation(asset, AssetEventType.TRANSFER_EXCEPTION, transferId, notes);
    }

    private void save(EquipmentAsset asset) {
        asset.setUpdatedAt(LocalDateTime.now(clock));
        assetRepository.save(asset);
    }
}
