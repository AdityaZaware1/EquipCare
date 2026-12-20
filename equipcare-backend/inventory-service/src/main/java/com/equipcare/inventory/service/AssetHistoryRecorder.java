package com.equipcare.inventory.service;

import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.entity.AssetHistory;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.enums.AssetEventType;
import com.equipcare.inventory.repository.AssetHistoryRepository;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Writes one line into an asset's history. Every asset change calls this,
 * so the "who / what / when" is always filled the same way.
 */
@Component
public class AssetHistoryRecorder {

    private final AssetHistoryRepository assetHistoryRepository;
    private final Clock clock;

    public AssetHistoryRecorder(AssetHistoryRepository assetHistoryRepository, Clock clock) {
        this.assetHistoryRepository = assetHistoryRepository;
        this.clock = clock;
    }

    /** Records an event that happens where the asset is now (from = to = its current hospital). */
    public void recordAtCurrentLocation(EquipmentAsset asset, AssetEventType eventType, String referenceId, String notes) {
        String hospitalId = asset.getCurrentHospitalId();
        record(asset.getAssetId(), eventType, hospitalId, hospitalId, referenceId, notes);
    }

    public void record(String assetId,
                       AssetEventType eventType,
                       String fromHospitalId,
                       String toHospitalId,
                       String referenceId,
                       String notes) {
        AssetHistory history = new AssetHistory();
        history.setHistoryId(String.format(InventoryConstants.HISTORY_ID_FORMAT,
                assetHistoryRepository.getNextHistoryNumber()));
        history.setAssetId(assetId);
        history.setEventType(eventType);
        history.setFromHospitalId(fromHospitalId);
        history.setToHospitalId(toHospitalId);
        history.setReferenceId(referenceId);
        history.setNotes(notes);
        history.setPerformedBy(CurrentUserHelper.getCurrentUser().getUserId());
        history.setEventAt(LocalDateTime.now(clock));
        assetHistoryRepository.save(history);
    }
}
