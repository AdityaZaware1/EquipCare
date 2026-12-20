package com.equipcare.inventory.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ForbiddenException;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.dto.AssetResponse;
import com.equipcare.inventory.dto.ReadinessUpdateRequest;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.enums.AssetEventType;
import com.equipcare.inventory.enums.AuditAction;
import com.equipcare.inventory.enums.MaintenanceStatus;
import com.equipcare.inventory.enums.OperationalStatus;
import com.equipcare.inventory.enums.PoolType;
import com.equipcare.inventory.enums.ReadinessCheckType;
import com.equipcare.inventory.repository.EquipmentAssetRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * POST /api/inventory/assets/{assetId}/readiness: maintenance-service tells us the result of a check
 * (maintenance, calibration, inspection or sanitization). Port of recordMaintenanceOutcome /
 * recordSanitizationOutcome in shared/core.js.
 *
 * The field changes per check live in ReadinessCheckApplier; the new operational status always comes
 * from AssetReadinessService (the one place for that rule).
 */
@Service
public class AssetReadinessUpdateService {

    /** A retired or lost asset is never worked on. */
    private static final List<OperationalStatus> CLOSED_STATUSES = List.of(
            OperationalStatus.RETIRED,
            OperationalStatus.LOST
    );

    private final EquipmentAssetRepository assetRepository;
    private final AssetQueryService assetQueryService;
    private final HospitalAccessGuard hospitalAccessGuard;
    private final ReadinessCheckApplier checkApplier;
    private final AssetReadinessService readinessService;
    private final AssetHistoryRecorder historyRecorder;
    private final AuditLogSender auditLogSender;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public AssetReadinessUpdateService(EquipmentAssetRepository assetRepository,
                                       AssetQueryService assetQueryService,
                                       HospitalAccessGuard hospitalAccessGuard,
                                       ReadinessCheckApplier checkApplier,
                                       AssetReadinessService readinessService,
                                       AssetHistoryRecorder historyRecorder,
                                       AuditLogSender auditLogSender,
                                       ApplicationEventPublisher eventPublisher,
                                       Clock clock) {
        this.assetRepository = assetRepository;
        this.assetQueryService = assetQueryService;
        this.hospitalAccessGuard = hospitalAccessGuard;
        this.checkApplier = checkApplier;
        this.readinessService = readinessService;
        this.historyRecorder = historyRecorder;
        this.auditLogSender = auditLogSender;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public AssetResponse updateReadiness(String assetId, ReadinessUpdateRequest request) {
        EquipmentAsset asset = assetQueryService.findAsset(assetId);
        checkCallerMayUpdate(asset, request);
        if (CLOSED_STATUSES.contains(asset.getOperationalStatus())) {
            throw new BusinessException(InventoryConstants.ASSET_NOT_WORKABLE_MESSAGE + asset.getOperationalStatus());
        }

        OperationalStatus oldStatus = asset.getOperationalStatus();
        checkApplier.apply(asset, request);
        OperationalStatus newStatus = readinessService.recomputeOperationalStatus(asset);
        asset.setUpdatedAt(LocalDateTime.now(clock));
        assetRepository.save(asset);

        recordHistoryAndAudit(asset, request, newStatus);
        publishIfRentalAssetBecameReady(asset, oldStatus, newStatus);
        return assetQueryService.toResponse(asset);
    }

    /**
     * Maintenance records MAINTENANCE / CALIBRATION / INSPECTION, Sanitization records SANITIZATION,
     * and a Hospital Manager may only mark an asset of their own hospital as "maintenance REQUIRED"
     * (that is what raising a maintenance ticket does).
     */
    private void checkCallerMayUpdate(EquipmentAsset asset, ReadinessUpdateRequest request) {
        String roleId = CurrentUserHelper.getCurrentUser().getRoleId();
        ReadinessCheckType checkType = request.getCheckType();

        if (RoleConstants.HOSPITAL_MANAGER.equals(roleId)) {
            hospitalAccessGuard.checkCanAccessAsset(asset);
            boolean marksRequired = checkType == ReadinessCheckType.MAINTENANCE
                    && request.getMaintenanceStatus() == MaintenanceStatus.REQUIRED;
            if (!marksRequired) {
                throw new ForbiddenException(InventoryConstants.HOSPITAL_MANAGER_READINESS_MESSAGE);
            }
            return;
        }
        boolean isSanitizationCheck = checkType == ReadinessCheckType.SANITIZATION;
        boolean isSanitizationRole = RoleConstants.SANITIZATION.equals(roleId);
        if (isSanitizationCheck != isSanitizationRole) {
            throw new ForbiddenException(InventoryConstants.WRONG_CHECK_TYPE_MESSAGE);
        }
    }

    /**
     * Phase 6: a RENTAL_POOL asset that just became AVAILABLE may be a returned rental waiting for its checks.
     * The event is handled after the commit (RentalAssetReadyNotifier), so this update never waits for rental-service.
     */
    private void publishIfRentalAssetBecameReady(EquipmentAsset asset, OperationalStatus oldStatus,
                                                 OperationalStatus newStatus) {
        boolean becameAvailable = oldStatus != OperationalStatus.AVAILABLE && newStatus == OperationalStatus.AVAILABLE;
        if (becameAvailable && asset.getPoolType() == PoolType.RENTAL_POOL) {
            eventPublisher.publishEvent(new RentalAssetReadyEvent(asset.getAssetId()));
        }
    }

    private void recordHistoryAndAudit(EquipmentAsset asset, ReadinessUpdateRequest request,
                                       OperationalStatus newStatus) {
        String assetId = asset.getAssetId();
        String notes = request.getCheckType() + " -> " + newStatus;
        if (request.getNotes() != null && !request.getNotes().isBlank()) {
            notes = notes + ". " + request.getNotes().trim();
        }
        historyRecorder.recordAtCurrentLocation(asset, historyEventFor(request.getCheckType()),
                request.getReferenceId(), notes);
        auditLogSender.sendAudit(AuditAction.ASSET_READINESS_UPDATED, InventoryConstants.AUDIT_ENTITY_ASSET,
                assetId, "Updated " + request.getCheckType() + " for " + assetId + " (now " + newStatus + ")");
    }

    private AssetEventType historyEventFor(ReadinessCheckType checkType) {
        return switch (checkType) {
            case MAINTENANCE -> AssetEventType.BIOMED_MAINTENANCE;
            case CALIBRATION -> AssetEventType.BIOMED_CALIBRATION;
            case INSPECTION -> AssetEventType.BIOMED_INSPECTION;
            case SANITIZATION -> AssetEventType.SANITIZATION_CERTIFIED;
        };
    }
}
