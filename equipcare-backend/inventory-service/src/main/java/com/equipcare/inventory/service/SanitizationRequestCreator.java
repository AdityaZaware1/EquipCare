package com.equipcare.inventory.service;

import com.equipcare.inventory.client.MaintenanceServiceClient;
import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.dto.InternalSanitizationRequest;
import com.equipcare.inventory.entity.EquipmentAsset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Asks maintenance-service to open a POST_USE sanitization request.
 *
 * IMPORTANT: this must never break the usage change. The asset is already SANITIZATION_PENDING,
 * so the sanitization team sees it in its queue anyway. If maintenance-service is down we only log a warning.
 */
@Service
public class SanitizationRequestCreator {

    private static final Logger LOGGER = LoggerFactory.getLogger(SanitizationRequestCreator.class);

    private final MaintenanceServiceClient maintenanceServiceClient;

    public SanitizationRequestCreator(MaintenanceServiceClient maintenanceServiceClient) {
        this.maintenanceServiceClient = maintenanceServiceClient;
    }

    public void createPostUseRequest(EquipmentAsset asset, String notes) {
        String reason = InventoryConstants.POST_USE_SANITIZATION_REASON;
        if (notes != null && !notes.isBlank()) {
            reason = reason + ": " + notes.trim();
        }
        InternalSanitizationRequest request = InternalSanitizationRequest.builder()
                .assetId(asset.getAssetId())
                .hospitalId(asset.getCurrentHospitalId())
                .reason(reason)
                .equipmentName(asset.getModel().getEquipmentName())
                .serialNumber(asset.getSerialNumber())
                .build();
        try {
            maintenanceServiceClient.createInternalSanitizationRequest(request);
        } catch (RuntimeException exception) {
            LOGGER.warn("Could not create a sanitization request for {} in maintenance-service: {}",
                    asset.getAssetId(), exception.getMessage());
        }
    }
}
