package com.equipcare.inventory.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.BusinessException;
import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.dto.AssetResponse;
import com.equipcare.inventory.dto.UsageRequest;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.enums.AlertSeverity;
import com.equipcare.inventory.enums.AssetCondition;
import com.equipcare.inventory.enums.AssetEventType;
import com.equipcare.inventory.enums.AuditAction;
import com.equipcare.inventory.enums.OperationalStatus;
import com.equipcare.inventory.enums.PoolType;
import com.equipcare.inventory.enums.SanitizationStatus;
import com.equipcare.inventory.repository.EquipmentAssetRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Hospital Manager marks an asset of their own hospital as "in use" or releases it again.
 * Port of Engine.setHospitalAssetUsage (shared/core.js).
 *
 * Change from the prototype: "release for sanitization" now sets the new status
 * SANITIZATION_PENDING (the prototype used INSPECTION_PENDING, which was confusing).
 */
@Service
public class AssetUsageService {

    /** A device in this condition must not be used on a patient. */
    private static final List<AssetCondition> UNUSABLE_CONDITIONS = List.of(
            AssetCondition.NEEDS_REPAIR,
            AssetCondition.DAMAGED,
            AssetCondition.DECOMMISSIONED
    );

    private final EquipmentAssetRepository assetRepository;
    private final AssetQueryService assetQueryService;
    private final HospitalAccessGuard hospitalAccessGuard;
    private final AssetReadinessRules readinessRules;
    private final AssetReadinessService readinessService;
    private final SanitizationRequestCreator sanitizationRequestCreator;
    private final AssetHistoryRecorder historyRecorder;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final Clock clock;

    public AssetUsageService(EquipmentAssetRepository assetRepository,
                             AssetQueryService assetQueryService,
                             HospitalAccessGuard hospitalAccessGuard,
                             AssetReadinessRules readinessRules,
                             AssetReadinessService readinessService,
                             SanitizationRequestCreator sanitizationRequestCreator,
                             AssetHistoryRecorder historyRecorder,
                             AuditLogSender auditLogSender,
                             NotificationSender notificationSender,
                             Clock clock) {
        this.assetRepository = assetRepository;
        this.assetQueryService = assetQueryService;
        this.hospitalAccessGuard = hospitalAccessGuard;
        this.readinessRules = readinessRules;
        this.readinessService = readinessService;
        this.sanitizationRequestCreator = sanitizationRequestCreator;
        this.historyRecorder = historyRecorder;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.clock = clock;
    }

    @Transactional
    public AssetResponse changeUsage(String assetId, UsageRequest request) {
        EquipmentAsset asset = assetQueryService.findAsset(assetId);
        // 403 when the asset is not at the Hospital Manager's own hospital.
        hospitalAccessGuard.checkCanAccessAsset(asset);
        if (asset.getPoolType() == PoolType.RENTAL_POOL) {
            throw new BusinessException("Rental pool equipment cannot be used for internal hospital work");
        }

        switch (request.getAction()) {
            case START_USE -> startUse(asset, request);
            case RELEASE_AVAILABLE -> releaseToAvailable(asset, request);
            case RELEASE_FOR_SANITIZATION -> releaseForSanitization(asset, request);
        }

        asset.setUpdatedAt(LocalDateTime.now(clock));
        assetRepository.save(asset);
        return assetQueryService.toResponse(asset);
    }

    /** AVAILABLE -> IN_USE, only when every safety check is OK. */
    private void startUse(EquipmentAsset asset, UsageRequest request) {
        String assetId = asset.getAssetId();
        String wardLocation = emptyToNull(request.getWardLocation());
        if (wardLocation == null) {
            throw new BusinessException("Please enter the ward or location where the equipment is used");
        }
        if (asset.getOperationalStatus() != OperationalStatus.AVAILABLE) {
            throw new BusinessException("Asset " + assetId + " must be AVAILABLE before marking In Use (current: "
                    + asset.getOperationalStatus() + ")");
        }
        if (readinessRules.isMaintenanceBlocked(asset)) {
            throw new BusinessException("Cannot use " + assetId
                    + ": a maintenance, calibration or inspection check is not cleared");
        }
        if (asset.getSanitizationStatus() != SanitizationStatus.CERTIFIED_CLEAN) {
            throw new BusinessException("Cannot use " + assetId + ": it is not certified clean");
        }
        if (UNUSABLE_CONDITIONS.contains(asset.getAssetCondition())) {
            throw new BusinessException("Cannot use " + assetId + ": condition is " + asset.getAssetCondition());
        }

        asset.setOperationalStatus(OperationalStatus.IN_USE);
        asset.setLocationLabel(wardLocation);

        historyRecorder.recordAtCurrentLocation(asset, AssetEventType.MARKED_IN_USE, wardLocation,
                "Marked IN_USE at " + wardLocation + addNotes(request.getNotes())
                        + ". Not shared with other hospitals while in clinical use.");
        auditLogSender.sendAudit(AuditAction.HOSPITAL_ASSET_IN_USE, InventoryConstants.AUDIT_ENTITY_ASSET,
                assetId, asset.getCurrentHospitalId() + " marked " + assetId + " IN_USE (" + wardLocation + ")");
    }

    /** IN_USE -> AVAILABLE (or blocked, if a check ran out while it was in use). */
    private void releaseToAvailable(EquipmentAsset asset, UsageRequest request) {
        checkIsInUse(asset);
        updateLocationIfGiven(asset, request.getWardLocation());
        asset.setOperationalStatus(OperationalStatus.AVAILABLE);
        readinessService.recomputeOperationalStatus(asset);

        String assetId = asset.getAssetId();
        historyRecorder.recordAtCurrentLocation(asset, AssetEventType.RELEASED_TO_AVAILABLE, asset.getLocationLabel(),
                "Released back to " + asset.getOperationalStatus() + addNotes(request.getNotes()));
        auditLogSender.sendAudit(AuditAction.HOSPITAL_ASSET_AVAILABLE, InventoryConstants.AUDIT_ENTITY_ASSET,
                assetId, asset.getCurrentHospitalId() + " released " + assetId + " back to AVAILABLE");
    }

    /**
     * IN_USE -> SANITIZATION_PENDING, tell the sanitization team, and open a POST_USE sanitization request
     * in maintenance-service (if that service is down, the usage change still succeeds).
     */
    private void releaseForSanitization(EquipmentAsset asset, UsageRequest request) {
        checkIsInUse(asset);
        updateLocationIfGiven(asset, request.getWardLocation());
        asset.setSanitizationStatus(SanitizationStatus.PENDING_SANITIZATION);
        asset.setOperationalStatus(OperationalStatus.AVAILABLE);
        readinessService.recomputeOperationalStatus(asset);

        String assetId = asset.getAssetId();
        String hospitalId = asset.getCurrentHospitalId();
        historyRecorder.recordAtCurrentLocation(asset, AssetEventType.RELEASED_FOR_SANITIZATION,
                asset.getLocationLabel(),
                "Clinical use ended; sent for sanitization before reuse or sharing" + addNotes(request.getNotes()));
        notificationSender.sendToRoles(List.of(RoleConstants.SANITIZATION), AlertSeverity.INFO,
                "Post-use sanitization required (" + assetId + ")",
                hospitalId + " finished clinical use of " + assetId
                        + " (" + asset.getLocationLabel() + "). Disinfect and certify it clean before reuse.",
                InventoryConstants.LINK_SANITIZATION_QUEUE, assetId);
        auditLogSender.sendAudit(AuditAction.HOSPITAL_ASSET_SANITIZATION_DUE, InventoryConstants.AUDIT_ENTITY_ASSET,
                assetId, hospitalId + " ended use of " + assetId + " and queued sanitization");
        sanitizationRequestCreator.createPostUseRequest(asset, request.getNotes());
    }

    private void checkIsInUse(EquipmentAsset asset) {
        if (asset.getOperationalStatus() != OperationalStatus.IN_USE) {
            throw new BusinessException("Asset " + asset.getAssetId() + " is not currently IN_USE");
        }
    }

    private void updateLocationIfGiven(EquipmentAsset asset, String wardLocation) {
        String location = emptyToNull(wardLocation);
        if (location != null) {
            asset.setLocationLabel(location);
        }
    }

    private String addNotes(String notes) {
        String cleanNotes = emptyToNull(notes);
        if (cleanNotes == null) {
            return "";
        }
        return ": " + cleanNotes;
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
