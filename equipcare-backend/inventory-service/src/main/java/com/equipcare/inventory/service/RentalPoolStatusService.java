package com.equipcare.inventory.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ForbiddenException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.dto.AssetResponse;
import com.equipcare.inventory.dto.RentalStatusRequest;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.enums.AssetCondition;
import com.equipcare.inventory.enums.AssetEventType;
import com.equipcare.inventory.enums.CustodyStatus;
import com.equipcare.inventory.enums.MaintenanceStatus;
import com.equipcare.inventory.enums.OperationalStatus;
import com.equipcare.inventory.enums.PoolType;
import com.equipcare.inventory.enums.RentalStatusAction;
import com.equipcare.inventory.enums.SanitizationStatus;
import com.equipcare.inventory.repository.EquipmentAssetRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Phase 5: rental-service reserves a rental-pool asset when a renter submits a request (RESERVE),
 * and frees it again when the request is cancelled or rejected (RELEASE).
 * Phase 6: the delivery and return steps (MARK_DISPATCHED, MARK_RENTED, MARK_RETURN_DISPATCHED, MARK_RETURNED).
 * Each action is allowed only from one starting status and only for the role whose step it is
 * (see RentalStatusAction).
 *
 * The asset row is locked first, so two requests for the same device cannot both reserve it.
 * Audit logs are written by rental-service (it knows the rental request); here we only write the asset history.
 * The owner hospital (current_hospital_id) never changes while the device is rented.
 */
@Service
public class RentalPoolStatusService {

    /** Only devices in this condition may go to a renter. */
    private static final List<AssetCondition> RENTABLE_CONDITIONS = List.of(
            AssetCondition.EXCELLENT,
            AssetCondition.GOOD
    );

    private final EquipmentAssetRepository assetRepository;
    private final AssetQueryService assetQueryService;
    private final HospitalAccessGuard hospitalAccessGuard;
    private final AssetReadinessRules readinessRules;
    private final AssetReadinessService readinessService;
    private final AssetHistoryRecorder historyRecorder;
    private final Clock clock;

    public RentalPoolStatusService(EquipmentAssetRepository assetRepository,
                                   AssetQueryService assetQueryService,
                                   HospitalAccessGuard hospitalAccessGuard,
                                   AssetReadinessRules readinessRules,
                                   AssetReadinessService readinessService,
                                   AssetHistoryRecorder historyRecorder,
                                   Clock clock) {
        this.assetRepository = assetRepository;
        this.assetQueryService = assetQueryService;
        this.hospitalAccessGuard = hospitalAccessGuard;
        this.readinessRules = readinessRules;
        this.readinessService = readinessService;
        this.historyRecorder = historyRecorder;
        this.clock = clock;
    }

    @Transactional
    public AssetResponse changeRentalStatus(String assetId, RentalStatusRequest request) {
        checkCallerMayDo(request.getAction());
        EquipmentAsset asset = findAndLock(assetId);
        // A Hospital Manager (rejecting a request, confirming a return) may only touch devices of their own hospital.
        hospitalAccessGuard.checkCanAccessAsset(asset);
        if (asset.getPoolType() != PoolType.RENTAL_POOL) {
            throw new BusinessException(InventoryConstants.NOT_RENTAL_POOL_MESSAGE + assetId);
        }

        String referenceId = request.getReferenceId();
        switch (request.getAction()) {
            case RESERVE -> reserve(asset, referenceId);
            case RELEASE -> release(asset, referenceId);
            case MARK_DISPATCHED -> markDispatched(asset, referenceId);
            case MARK_RENTED -> markRented(asset, referenceId);
            case MARK_RETURN_DISPATCHED -> markReturnDispatched(asset, referenceId);
            case MARK_RETURNED -> markReturned(asset, referenceId, request.getCondition());
        }

        asset.setUpdatedAt(LocalDateTime.now(clock));
        assetRepository.save(asset);
        return assetQueryService.toResponse(asset);
    }

    /** AVAILABLE and ready -> RESERVED. */
    private void reserve(EquipmentAsset asset, String referenceId) {
        String assetId = asset.getAssetId();
        if (asset.getOperationalStatus() != OperationalStatus.AVAILABLE) {
            throw new BusinessException(String.format(InventoryConstants.RENTAL_RESERVE_NOT_AVAILABLE_MESSAGE,
                    assetId, asset.getOperationalStatus()));
        }
        List<String> problems = findReadinessProblems(asset);
        if (!problems.isEmpty()) {
            throw new BusinessException(String.format(InventoryConstants.RENTAL_RESERVE_NOT_READY_MESSAGE,
                    assetId, String.join("; ", problems)));
        }

        asset.setOperationalStatus(OperationalStatus.RESERVED);
        historyRecorder.recordAtCurrentLocation(asset, AssetEventType.RENTAL_RESERVED, referenceId,
                "Reserved for rental request " + referenceId);
    }

    /** RESERVED -> whatever the checks say (normally AVAILABLE). */
    private void release(EquipmentAsset asset, String referenceId) {
        if (asset.getOperationalStatus() != OperationalStatus.RESERVED) {
            throw new BusinessException(String.format(InventoryConstants.RENTAL_RELEASE_NOT_RESERVED_MESSAGE,
                    asset.getAssetId(), asset.getOperationalStatus()));
        }
        // recompute skips RESERVED assets, so first take the hold away, then let THE status rule decide.
        asset.setOperationalStatus(OperationalStatus.AVAILABLE);
        readinessService.recomputeOperationalStatus(asset);
        historyRecorder.recordAtCurrentLocation(asset, AssetEventType.RENTAL_RELEASED, referenceId,
                "Rental hold released (" + referenceId + "), now " + asset.getOperationalStatus());
    }

    /** RESERVED -> IN_TRANSIT: a driver is taking the device to the renter. */
    private void markDispatched(EquipmentAsset asset, String referenceId) {
        checkStartStatus(asset, OperationalStatus.RESERVED, RentalStatusAction.MARK_DISPATCHED);
        asset.setOperationalStatus(OperationalStatus.IN_TRANSIT);
        asset.setCustodyStatus(CustodyStatus.IN_TRANSIT_LOGISTICS);
        historyRecorder.recordAtCurrentLocation(asset, AssetEventType.RENTAL_DISPATCHED, referenceId,
                "Dispatched to the renter (" + referenceId + ")");
    }

    /** IN_TRANSIT -> RENTED: the renter gave the OTP and has the device. */
    private void markRented(EquipmentAsset asset, String referenceId) {
        checkStartStatus(asset, OperationalStatus.IN_TRANSIT, RentalStatusAction.MARK_RENTED);
        asset.setOperationalStatus(OperationalStatus.RENTED);
        asset.setCustodyStatus(CustodyStatus.WITH_RENTER);
        historyRecorder.recordAtCurrentLocation(asset, AssetEventType.RENTAL_DELIVERED, referenceId,
                "Delivered to the renter (" + referenceId + ")");
    }

    /** RENTED -> IN_TRANSIT: a driver collected the device from the renter. */
    private void markReturnDispatched(EquipmentAsset asset, String referenceId) {
        checkStartStatus(asset, OperationalStatus.RENTED, RentalStatusAction.MARK_RETURN_DISPATCHED);
        asset.setOperationalStatus(OperationalStatus.IN_TRANSIT);
        asset.setCustodyStatus(CustodyStatus.IN_TRANSIT_LOGISTICS);
        historyRecorder.recordAtCurrentLocation(asset, AssetEventType.RENTAL_DISPATCHED, referenceId,
                "Return pickup on the way back to the hospital (" + referenceId + ")");
    }

    /**
     * IN_TRANSIT -> back in the owning hospital's custody. A returned device always needs a maintenance check
     * and a cleaning, so maintenance becomes REQUIRED and sanitization PENDING; then THE status rule decides
     * (normally MAINTENANCE first, then SANITIZATION_PENDING, then AVAILABLE).
     */
    private void markReturned(EquipmentAsset asset, String referenceId, AssetCondition condition) {
        checkStartStatus(asset, OperationalStatus.IN_TRANSIT, RentalStatusAction.MARK_RETURNED);
        asset.setCustodyStatus(CustodyStatus.HOSPITAL_CUSTODY);
        asset.setMaintenanceStatus(MaintenanceStatus.REQUIRED);
        asset.setSanitizationStatus(SanitizationStatus.PENDING_SANITIZATION);
        if (condition != null) {
            asset.setAssetCondition(condition);
        }
        // recompute skips IN_TRANSIT assets, so first take the transit status away, then let THE rule decide.
        asset.setOperationalStatus(OperationalStatus.AVAILABLE);
        readinessService.recomputeOperationalStatus(asset);
        historyRecorder.recordAtCurrentLocation(asset, AssetEventType.RENTAL_RETURNED, referenceId,
                "Returned to the hospital (" + referenceId + ", condition " + asset.getAssetCondition() + "), now "
                        + asset.getOperationalStatus());
    }

    private void checkStartStatus(EquipmentAsset asset, OperationalStatus expectedStatus, RentalStatusAction action) {
        if (asset.getOperationalStatus() != expectedStatus) {
            throw new BusinessException(String.format(InventoryConstants.RENTAL_WRONG_START_STATUS_MESSAGE,
                    asset.getAssetId(), asset.getOperationalStatus(), action));
        }
    }

    /**
     * Each action belongs to one step of the rental flow, so only that step's role may do it:
     * renter / Hospital Manager reserve and release, Logistics moves the device, the Hospital Manager
     * confirms the return.
     */
    private void checkCallerMayDo(RentalStatusAction action) {
        String roleId = CurrentUserHelper.getCurrentUser().getRoleId();
        List<String> allowedRoles = switch (action) {
            case RESERVE, RELEASE -> List.of(RoleConstants.HOSPITAL_MANAGER, RoleConstants.EXTERNAL_RENTER);
            case MARK_DISPATCHED, MARK_RENTED, MARK_RETURN_DISPATCHED -> List.of(RoleConstants.LOGISTICS);
            case MARK_RETURNED -> List.of(RoleConstants.HOSPITAL_MANAGER);
        };
        if (!allowedRoles.contains(roleId)) {
            throw new ForbiddenException(String.format(InventoryConstants.RENTAL_ACTION_NOT_ALLOWED_MESSAGE, action));
        }
    }

    /** Same readiness rule as rental-service's "bookable" check (contract §0.3). Empty list = ready. */
    private List<String> findReadinessProblems(EquipmentAsset asset) {
        List<String> problems = new ArrayList<>();
        if (readinessRules.isMaintenanceBlocked(asset)) {
            problems.add("a maintenance, calibration or inspection check is not cleared");
        }
        if (asset.getSanitizationStatus() != SanitizationStatus.CERTIFIED_CLEAN) {
            problems.add("it is not certified clean");
        }
        if (!RENTABLE_CONDITIONS.contains(asset.getAssetCondition())) {
            problems.add("condition is " + asset.getAssetCondition());
        }
        return problems;
    }

    private EquipmentAsset findAndLock(String assetId) {
        List<EquipmentAsset> lockedAssets = assetRepository.findAllByIdForUpdate(List.of(assetId));
        if (lockedAssets.isEmpty()) {
            throw new ResourceNotFoundException("Asset", assetId);
        }
        return lockedAssets.get(0);
    }
}
