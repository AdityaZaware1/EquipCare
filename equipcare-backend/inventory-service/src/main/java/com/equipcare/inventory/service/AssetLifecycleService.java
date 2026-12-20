package com.equipcare.inventory.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.dto.AssetResponse;
import com.equipcare.inventory.dto.ReclassifyRequest;
import com.equipcare.inventory.dto.UpdateAssetRequest;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.enums.AssetCondition;
import com.equipcare.inventory.enums.AssetEventType;
import com.equipcare.inventory.enums.AuditAction;
import com.equipcare.inventory.enums.OperationalStatus;
import com.equipcare.inventory.enums.PoolType;
import com.equipcare.inventory.repository.EquipmentAssetRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Inventory Manager actions on one asset: edit details, change pool (reclassify), retire.
 * Ported from Engine.reclassifyAssetPool and Engine.retireEquipmentAsset (shared/core.js).
 * Assets are never deleted: retiring keeps the row and its full history.
 */
@Service
public class AssetLifecycleService {

    /** An asset that is promised, moving, rented out or gone cannot change pool. */
    private static final List<OperationalStatus> NO_RECLASSIFY_STATUSES = List.of(
            OperationalStatus.RESERVED,
            OperationalStatus.IN_TRANSIT,
            OperationalStatus.RENTED,
            OperationalStatus.RETIRED,
            OperationalStatus.LOST
    );

    /** An asset that is promised, moving, rented out or already retired cannot be retired. */
    private static final List<OperationalStatus> NO_RETIRE_STATUSES = List.of(
            OperationalStatus.RESERVED,
            OperationalStatus.IN_TRANSIT,
            OperationalStatus.RENTED,
            OperationalStatus.RETIRED
    );

    private final EquipmentAssetRepository assetRepository;
    private final AssetQueryService assetQueryService;
    private final AssetHistoryRecorder historyRecorder;
    private final OrgLookupService orgLookupService;
    private final AuditLogSender auditLogSender;
    private final Clock clock;

    public AssetLifecycleService(EquipmentAssetRepository assetRepository,
                                 AssetQueryService assetQueryService,
                                 AssetHistoryRecorder historyRecorder,
                                 OrgLookupService orgLookupService,
                                 AuditLogSender auditLogSender,
                                 Clock clock) {
        this.assetRepository = assetRepository;
        this.assetQueryService = assetQueryService;
        this.historyRecorder = historyRecorder;
        this.orgLookupService = orgLookupService;
        this.auditLogSender = auditLogSender;
        this.clock = clock;
    }

    /** Corrects location, condition, supplier, invoice and warranty. Retired assets are read-only. */
    @Transactional
    public AssetResponse updateAsset(String assetId, UpdateAssetRequest request) {
        EquipmentAsset asset = assetQueryService.findAsset(assetId);
        if (asset.getOperationalStatus() == OperationalStatus.RETIRED) {
            throw new BusinessException("Retired equipment cannot be edited");
        }

        asset.setLocationLabel(emptyToNull(request.getLocationLabel()));
        asset.setAssetCondition(request.getCondition());
        asset.setSupplierName(emptyToNull(request.getSupplierName()));
        asset.setInvoiceReference(emptyToNull(request.getInvoiceReference()));
        asset.setWarrantyExpiryDate(request.getWarrantyExpiryDate());
        asset.setUpdatedAt(LocalDateTime.now(clock));
        assetRepository.save(asset);

        historyRecorder.recordAtCurrentLocation(asset, AssetEventType.ASSET_UPDATED, assetId,
                "Details updated (condition " + asset.getAssetCondition() + ")");
        auditLogSender.sendAudit(AuditAction.ASSET_UPDATED, InventoryConstants.AUDIT_ENTITY_ASSET,
                assetId, "Updated details of " + assetId);
        return assetQueryService.toResponse(asset);
    }

    /** Moves an asset to another pool (FIXED_RESERVE / INTERNAL_SHARING / RENTAL_POOL). */
    @Transactional
    public AssetResponse reclassify(String assetId, ReclassifyRequest request) {
        EquipmentAsset asset = assetQueryService.findAsset(assetId);
        OperationalStatus status = asset.getOperationalStatus();
        if (NO_RECLASSIFY_STATUSES.contains(status)) {
            throw new BusinessException("Cannot reclassify while status is " + status);
        }

        PoolType oldPoolType = asset.getPoolType();
        PoolType newPoolType = request.getPoolType();
        if (newPoolType == oldPoolType) {
            throw new BusinessException("Asset " + assetId + " is already in " + newPoolType);
        }

        String designatedHospitalId = null;
        if (newPoolType == PoolType.FIXED_RESERVE) {
            designatedHospitalId = emptyToNull(request.getDesignatedReserveHospitalId());
            if (designatedHospitalId == null) {
                throw new BusinessException("Fixed Reserve requires a designated active hospital");
            }
            orgLookupService.checkHospitalIsActive(designatedHospitalId);
        }

        asset.setPoolType(newPoolType);
        asset.setDesignatedReserveHospitalId(designatedHospitalId);
        asset.setUpdatedAt(LocalDateTime.now(clock));
        assetRepository.save(asset);

        String notes = "Pool changed " + oldPoolType + " -> " + newPoolType + addReason(request.getReason());
        historyRecorder.recordAtCurrentLocation(asset, AssetEventType.POOL_RECLASSIFIED, assetId, notes);
        auditLogSender.sendAudit(AuditAction.POOL_RECLASSIFIED, InventoryConstants.AUDIT_ENTITY_ASSET,
                assetId, "Reclassified " + assetId + " from " + oldPoolType + " to " + newPoolType);
        return assetQueryService.toResponse(asset);
    }

    /** Takes an asset out of service for good: status RETIRED, condition DECOMMISSIONED. */
    @Transactional
    public AssetResponse retire(String assetId, String reason) {
        EquipmentAsset asset = assetQueryService.findAsset(assetId);
        OperationalStatus status = asset.getOperationalStatus();
        if (NO_RETIRE_STATUSES.contains(status)) {
            throw new BusinessException("Cannot retire equipment while status is " + status);
        }

        String retireReason = emptyToNull(reason);
        if (retireReason == null) {
            retireReason = InventoryConstants.DEFAULT_RETIRE_REASON;
        }

        asset.setOperationalStatus(OperationalStatus.RETIRED);
        asset.setAssetCondition(AssetCondition.DECOMMISSIONED);
        asset.setUpdatedAt(LocalDateTime.now(clock));
        assetRepository.save(asset);

        historyRecorder.recordAtCurrentLocation(asset, AssetEventType.ASSET_RETIRED, assetId,
                "Retired: " + retireReason);
        auditLogSender.sendAudit(AuditAction.ASSET_RETIRED, InventoryConstants.AUDIT_ENTITY_ASSET,
                assetId, "Retired " + assetId + " (" + retireReason + "). History preserved.");
        return assetQueryService.toResponse(asset);
    }

    private String addReason(String reason) {
        String cleanReason = emptyToNull(reason);
        if (cleanReason == null) {
            return "";
        }
        return ". Reason: " + cleanReason;
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
