package com.equipcare.inventory.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.dto.AllocationResponse;
import com.equipcare.inventory.dto.DecisionRequest;
import com.equipcare.inventory.dto.HospitalSummary;
import com.equipcare.inventory.entity.Allocation;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.entity.EquipmentRequest;
import com.equipcare.inventory.entity.Transfer;
import com.equipcare.inventory.enums.AlertSeverity;
import com.equipcare.inventory.enums.AllocationStatus;
import com.equipcare.inventory.enums.AssetEventType;
import com.equipcare.inventory.enums.AuditAction;
import com.equipcare.inventory.enums.TransferStatus;
import com.equipcare.inventory.repository.AllocationRepository;
import com.equipcare.inventory.repository.EquipmentAssetRepository;
import com.equipcare.inventory.repository.TransferRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Allocations: the Inventory Manager gives chosen assets to a request, or cancels that before dispatch.
 * Ported from Engine.processRequestDecision (ALLOCATE part) and Engine.cancelAllocation (shared/core.js).
 *
 * ALLOCATE creates, PER SOURCE, one Allocation (PENDING_DISPATCH) + one Transfer (PENDING_LOGISTICS),
 * marks the assets RESERVED and raises the request's fulfilled quantity - all in one transaction.
 */
@Service
public class AllocationService {

    private final AllocationRepository allocationRepository;
    private final TransferRepository transferRepository;
    private final EquipmentAssetRepository assetRepository;
    private final EligibilityService eligibilityService;
    private final ReserveHeadroomCalculator headroomCalculator;
    private final AssetMovementService assetMovementService;
    private final RequestProgressUpdater requestProgressUpdater;
    private final SharingResponseAssembler responseAssembler;
    private final OrgLookupService orgLookupService;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final Clock clock;
    private final int defaultEtaDays;

    public AllocationService(AllocationRepository allocationRepository,
                             TransferRepository transferRepository,
                             EquipmentAssetRepository assetRepository,
                             EligibilityService eligibilityService,
                             ReserveHeadroomCalculator headroomCalculator,
                             AssetMovementService assetMovementService,
                             RequestProgressUpdater requestProgressUpdater,
                             SharingResponseAssembler responseAssembler,
                             OrgLookupService orgLookupService,
                             AuditLogSender auditLogSender,
                             NotificationSender notificationSender,
                             Clock clock,
                             @Value("${app.transfer.default-eta-days}") int defaultEtaDays) {
        this.allocationRepository = allocationRepository;
        this.transferRepository = transferRepository;
        this.assetRepository = assetRepository;
        this.eligibilityService = eligibilityService;
        this.headroomCalculator = headroomCalculator;
        this.assetMovementService = assetMovementService;
        this.requestProgressUpdater = requestProgressUpdater;
        this.responseAssembler = responseAssembler;
        this.orgLookupService = orgLookupService;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.clock = clock;
        this.defaultEtaDays = defaultEtaDays;
    }

    // ------------------------------------------------------------------
    // Reading
    // ------------------------------------------------------------------

    /** Newest first. status is optional. */
    @Transactional(readOnly = true)
    public List<AllocationResponse> listAllocations(AllocationStatus status) {
        List<AllocationResponse> allocationResponses = new ArrayList<>();
        for (Allocation allocation : allocationRepository.findAllByOrderByCreatedAtDescAllocationIdDesc()) {
            if (status == null || status == allocation.getStatus()) {
                allocationResponses.add(responseAssembler.toAllocationResponse(allocation));
            }
        }
        return allocationResponses;
    }

    // ------------------------------------------------------------------
    // ALLOCATE (called by EquipmentRequestService.decide, inside its transaction)
    // ------------------------------------------------------------------

    @Transactional
    public void allocate(EquipmentRequest request, DecisionRequest decision) {
        orgLookupService.checkHospitalIsActive(request.getHospitalId());

        List<String> assetIds = cleanAssetIds(decision.getAssetIds());
        checkCount(assetIds.size(), request.getRemainingQuantity());
        LocalDate expectedDeliveryDate = resolveExpectedDeliveryDate(decision.getExpectedDeliveryDate(), request);

        // 1. Load (and lock) the assets, then check every one of them again on the server.
        List<EquipmentAsset> assets = loadAssets(assetIds);
        Map<String, HospitalSummary> hospitalsById = orgLookupService.getHospitalsByIdOrEmpty();
        for (EquipmentAsset asset : assets) {
            checkAssetFitsRequest(asset, request, hospitalsById);
        }

        // 2. Group by source and make sure no source goes below its reserve floor.
        Map<String, List<EquipmentAsset>> assetsBySource = groupBySource(assets);
        for (Map.Entry<String, List<EquipmentAsset>> entry : assetsBySource.entrySet()) {
            checkReserveStillHolds(entry.getKey(), entry.getValue().size(), request);
        }

        // 3. One allocation + one transfer per source.
        String notes = emptyToNull(decision.getNotes());
        List<Transfer> createdTransfers = new ArrayList<>();
        for (Map.Entry<String, List<EquipmentAsset>> entry : assetsBySource.entrySet()) {
            createdTransfers.add(createAllocationWithTransfer(request, entry.getKey(), entry.getValue(),
                    expectedDeliveryDate, notes));
        }

        // 4. Update the request and tell everybody.
        LocalDateTime now = LocalDateTime.now(clock);
        request.setDecisionNotes(notes);
        request.setDecidedBy(CurrentUserHelper.getCurrentUser().getUserId());
        request.setDecidedAt(now);
        requestProgressUpdater.addAllocatedUnits(request, assets.size());
        sendAllocationMessages(request, assetIds, createdTransfers);
    }

    /** Removes blanks and duplicates, keeps the order React sent. */
    private List<String> cleanAssetIds(List<String> rawAssetIds) {
        Set<String> uniqueIds = new LinkedHashSet<>();
        if (rawAssetIds != null) {
            for (String assetId : rawAssetIds) {
                if (assetId != null && !assetId.isBlank()) {
                    uniqueIds.add(assetId.trim());
                }
            }
        }
        return new ArrayList<>(uniqueIds);
    }

    private void checkCount(int selectedCount, int remainingQuantity) {
        if (selectedCount == 0) {
            throw new BusinessException("Select at least one asset to allocate");
        }
        if (selectedCount > remainingQuantity) {
            throw new BusinessException("Selected " + selectedCount + " assets but only "
                    + remainingQuantity + " are still needed");
        }
    }

    /** Given date (not in the past), else the request's required-by date, else today + default days. */
    private LocalDate resolveExpectedDeliveryDate(LocalDate givenDate, EquipmentRequest request) {
        LocalDate today = LocalDate.now(clock);
        if (givenDate != null) {
            if (givenDate.isBefore(today)) {
                throw new BusinessException("Expected delivery date cannot be in the past");
            }
            return givenDate;
        }
        if (request.getRequiredBy() != null) {
            return request.getRequiredBy();
        }
        return today.plusDays(defaultEtaDays);
    }

    private List<EquipmentAsset> loadAssets(List<String> assetIds) {
        List<EquipmentAsset> assets = assetRepository.findAllByIdForUpdate(assetIds);
        if (assets.size() == assetIds.size()) {
            return assets;
        }
        for (String assetId : assetIds) {
            boolean found = false;
            for (EquipmentAsset asset : assets) {
                if (asset.getAssetId().equals(assetId)) {
                    found = true;
                }
            }
            if (!found) {
                throw new BusinessException("Asset " + assetId + " not found");
            }
        }
        return assets;
    }

    /** Right model, not already at the requesting hospital, and eligible right now. */
    private void checkAssetFitsRequest(EquipmentAsset asset,
                                       EquipmentRequest request,
                                       Map<String, HospitalSummary> hospitalsById) {
        String assetId = asset.getAssetId();
        String requestedModelId = request.getModel().getModelId();
        if (!asset.getModel().getModelId().equals(requestedModelId)) {
            throw new BusinessException("Asset " + assetId + " is not model " + requestedModelId);
        }
        if (Objects.equals(asset.getCurrentHospitalId(), request.getHospitalId())) {
            throw new BusinessException("Asset " + assetId + " is already at the requesting hospital");
        }
        List<String> reasons = eligibilityService.check(asset, hospitalsById).getReasons();
        if (!reasons.isEmpty()) {
            throw new BusinessException("Asset " + assetId + " is not eligible: " + String.join("; ", reasons));
        }
    }

    /** Key = source hospital id (null = central warehouse). */
    private Map<String, List<EquipmentAsset>> groupBySource(List<EquipmentAsset> assets) {
        Map<String, List<EquipmentAsset>> assetsBySource = new LinkedHashMap<>();
        for (EquipmentAsset asset : assets) {
            String sourceHospitalId = asset.getCurrentHospitalId();
            if (!assetsBySource.containsKey(sourceHospitalId)) {
                assetsBySource.put(sourceHospitalId, new ArrayList<>());
            }
            assetsBySource.get(sourceHospitalId).add(asset);
        }
        return assetsBySource;
    }

    private void checkReserveStillHolds(String sourceHospitalId, int pickCount, EquipmentRequest request) {
        ReserveHeadroom headroom = headroomCalculator.calculate(sourceHospitalId, request.getModel());
        if (headroom.limitPick(pickCount) < pickCount) {
            throw new BusinessException("Reserve breach at " + sourceHospitalId + ": taking " + pickCount
                    + " would leave " + (headroom.getUsableCount() - pickCount) + " usable, minimum is "
                    + headroom.getRequiredMinimum());
        }
    }

    /** Creates the allocation (with its asset rows) and its transfer, and reserves the assets. */
    private Transfer createAllocationWithTransfer(EquipmentRequest request,
                                                  String sourceHospitalId,
                                                  List<EquipmentAsset> assets,
                                                  LocalDate expectedDeliveryDate,
                                                  String notes) {
        LocalDateTime now = LocalDateTime.now(clock);

        Allocation allocation = new Allocation();
        allocation.setAllocationId(String.format(InventoryConstants.ALLOCATION_ID_FORMAT,
                allocationRepository.getNextAllocationNumber()));
        allocation.setRequestId(request.getRequestId());
        allocation.setSourceHospitalId(sourceHospitalId);
        allocation.setDestinationHospitalId(request.getHospitalId());
        allocation.setModel(request.getModel());
        allocation.setAllocatedBy(CurrentUserHelper.getCurrentUser().getUserId());
        allocation.setAllocationDate(now.toLocalDate());
        allocation.setExpectedDeliveryDate(expectedDeliveryDate);
        allocation.setStatus(AllocationStatus.PENDING_DISPATCH);
        allocation.setNotes(notes);
        allocation.setCreatedAt(now);
        allocation.setUpdatedAt(now);
        allocation.setAssets(new ArrayList<>(assets));
        allocationRepository.save(allocation);

        Transfer transfer = new Transfer();
        transfer.setTransferId(String.format(InventoryConstants.TRANSFER_ID_FORMAT,
                transferRepository.getNextTransferNumber()));
        transfer.setAllocation(allocation);
        transfer.setSourceHospitalId(sourceHospitalId);
        transfer.setDestinationHospitalId(request.getHospitalId());
        transfer.setExpectedDeliveryDate(expectedDeliveryDate);
        transfer.setStatus(TransferStatus.PENDING_LOGISTICS);
        transfer.setCreatedAt(now);
        transfer.setUpdatedAt(now);
        transferRepository.save(transfer);

        String historyNotes = "Reserved for " + request.getRequestId() + " -> transfer " + transfer.getTransferId();
        for (EquipmentAsset asset : assets) {
            assetMovementService.reserve(asset, allocation.getAllocationId(), request.getHospitalId(), historyNotes);
        }
        return transfer;
    }

    /** Audit ALLOCATION_APPROVED, bell for logistics (central, no hospital) and for the receiving Hospital Manager. */
    private void sendAllocationMessages(EquipmentRequest request, List<String> assetIds, List<Transfer> transfers) {
        List<String> transferIds = new ArrayList<>();
        for (Transfer transfer : transfers) {
            transferIds.add(transfer.getTransferId());
        }
        String requestId = request.getRequestId();
        String transferList = String.join(", ", transferIds);
        String summary = "Allocated " + String.join(", ", assetIds) + " for " + requestId
                + " (" + request.getHospitalId() + "); transfer(s) " + transferList;

        auditLogSender.sendAudit(AuditAction.ALLOCATION_APPROVED, InventoryConstants.AUDIT_ENTITY_REQUEST, requestId, summary);
        notificationSender.sendToRoles(List.of(RoleConstants.LOGISTICS), AlertSeverity.INFO,
                "New transfer order(s) " + transferList, summary,
                InventoryConstants.LINK_LOGISTICS_TRANSFER_ORDERS, transferIds.get(0));
        notificationSender.sendToHospitalManager(request.getHospitalId(), AlertSeverity.INFO,
                "Equipment allocated for " + requestId,
                assetIds.size() + " x " + request.getModel().getEquipmentName() + " allocated. Transfer(s) " + transferList,
                InventoryConstants.LINK_HOSPITAL_DELIVERIES, requestId);
    }

    // ------------------------------------------------------------------
    // Cancel
    // ------------------------------------------------------------------

    /**
     * Cancels an allocation BEFORE dispatch: assets back to AVAILABLE, allocation + transfer CANCELLED,
     * request fulfilled quantity reduced. After dispatch logistics must report an exception instead.
     */
    @Transactional
    public AllocationResponse cancelAllocation(String allocationId, String reason) {
        Allocation allocation = allocationRepository.findById(allocationId)
                .orElseThrow(() -> new ResourceNotFoundException("Allocation", allocationId));
        if (AllocationStatus.FINISHED_STATUSES.contains(allocation.getStatus())) {
            throw new BusinessException("Allocation " + allocationId + " is " + allocation.getStatus()
                    + " and cannot be cancelled");
        }
        Transfer transfer = transferRepository.findByAllocationAllocationId(allocationId).orElse(null);
        if (transfer != null && !TransferStatus.BEFORE_DISPATCH_STATUSES.contains(transfer.getStatus())) {
            throw new BusinessException(InventoryConstants.CANCEL_AFTER_DISPATCH_MESSAGE);
        }

        String cleanReason = emptyToNull(reason);
        String notes = "Allocation " + allocationId + " cancelled before dispatch" + addReason(cleanReason);
        for (EquipmentAsset asset : allocation.getAssets()) {
            assetMovementService.releaseToAvailable(asset, AssetEventType.ALLOCATION_CANCELLED, allocationId, notes);
        }

        LocalDateTime now = LocalDateTime.now(clock);
        allocation.setStatus(AllocationStatus.CANCELLED);
        allocation.setNotes(notes);
        allocation.setUpdatedAt(now);
        allocationRepository.save(allocation);
        if (transfer != null) {
            transfer.setStatus(TransferStatus.CANCELLED);
            transfer.setExceptionReason(notes);
            transfer.setUpdatedAt(now);
            transferRepository.save(transfer);
        }
        requestProgressUpdater.removeAllocatedUnits(allocation.getRequestId(), allocation.getAssets().size());

        auditLogSender.sendAudit(AuditAction.ALLOCATION_CANCELLED, InventoryConstants.AUDIT_ENTITY_ALLOCATION,
                allocationId, notes);
        return responseAssembler.toAllocationResponse(allocation);
    }

    private String addReason(String reason) {
        if (reason == null) {
            return "";
        }
        return ". Reason: " + reason;
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
