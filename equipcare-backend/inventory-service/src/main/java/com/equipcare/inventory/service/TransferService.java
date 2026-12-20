package com.equipcare.inventory.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.dto.DeliverRequest;
import com.equipcare.inventory.dto.SchedulePickupRequest;
import com.equipcare.inventory.dto.TransferExceptionRequest;
import com.equipcare.inventory.dto.TransferResponse;
import com.equipcare.inventory.entity.Allocation;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.entity.Expense;
import com.equipcare.inventory.entity.Transfer;
import com.equipcare.inventory.enums.AlertSeverity;
import com.equipcare.inventory.enums.AllocationStatus;
import com.equipcare.inventory.enums.AssetEventType;
import com.equipcare.inventory.enums.AuditAction;
import com.equipcare.inventory.enums.CostCenter;
import com.equipcare.inventory.enums.ExpenseType;
import com.equipcare.inventory.enums.OperationalStatus;
import com.equipcare.inventory.enums.ReceivingCondition;
import com.equipcare.inventory.enums.TransferExceptionType;
import com.equipcare.inventory.enums.TransferStatus;
import com.equipcare.inventory.repository.AllocationRepository;
import com.equipcare.inventory.repository.ExpenseRepository;
import com.equipcare.inventory.repository.TransferRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Transfers: reading them, and the logistics team's actions
 * (schedule pickup, dispatch, deliver, report exception). Port of Engine.updateTransferLogistics (shared/core.js).
 * The receiving hospital's confirmation is in TransferReceiptService.
 */
@Service
public class TransferService {

    private final TransferRepository transferRepository;
    private final AllocationRepository allocationRepository;
    private final ExpenseRepository expenseRepository;
    private final EligibilityService eligibilityService;
    private final AssetMovementService assetMovementService;
    private final RequestProgressUpdater requestProgressUpdater;
    private final SharingResponseAssembler responseAssembler;
    private final HospitalAccessGuard hospitalAccessGuard;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final Clock clock;
    private final String defaultVehicle;
    private final String currency;

    public TransferService(TransferRepository transferRepository,
                           AllocationRepository allocationRepository,
                           ExpenseRepository expenseRepository,
                           EligibilityService eligibilityService,
                           AssetMovementService assetMovementService,
                           RequestProgressUpdater requestProgressUpdater,
                           SharingResponseAssembler responseAssembler,
                           HospitalAccessGuard hospitalAccessGuard,
                           AuditLogSender auditLogSender,
                           NotificationSender notificationSender,
                           Clock clock,
                           @Value("${app.transfer.default-vehicle}") String defaultVehicle,
                           @Value("${app.currency}") String currency) {
        this.transferRepository = transferRepository;
        this.allocationRepository = allocationRepository;
        this.expenseRepository = expenseRepository;
        this.eligibilityService = eligibilityService;
        this.assetMovementService = assetMovementService;
        this.requestProgressUpdater = requestProgressUpdater;
        this.responseAssembler = responseAssembler;
        this.hospitalAccessGuard = hospitalAccessGuard;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.clock = clock;
        this.defaultVehicle = defaultVehicle;
        this.currency = currency;
    }

    // ------------------------------------------------------------------
    // Reading
    // ------------------------------------------------------------------

    /** Newest first. A Hospital Manager only sees transfers coming TO their hospital. */
    @Transactional(readOnly = true)
    public List<TransferResponse> listTransfers(TransferStatus status, String requestedDestinationHospitalId) {
        String destinationHospitalId = hospitalAccessGuard.resolveHospitalFilter(emptyToNull(requestedDestinationHospitalId));

        List<Transfer> transfers;
        if (destinationHospitalId == null) {
            transfers = transferRepository.findAllByOrderByCreatedAtDescTransferIdDesc();
        } else {
            transfers = transferRepository.findByDestinationHospitalIdOrderByCreatedAtDescTransferIdDesc(destinationHospitalId);
        }

        List<Transfer> matchingTransfers = new ArrayList<>();
        for (Transfer transfer : transfers) {
            if (status == null || status == transfer.getStatus()) {
                matchingTransfers.add(transfer);
            }
        }
        return responseAssembler.toTransferResponses(matchingTransfers);
    }

    @Transactional(readOnly = true)
    public TransferResponse getTransfer(String transferId) {
        Transfer transfer = findTransfer(transferId);
        hospitalAccessGuard.checkOwnHospital(transfer.getDestinationHospitalId(),
                InventoryConstants.OTHER_HOSPITAL_TRANSFER_MESSAGE);
        return responseAssembler.toTransferResponse(transfer);
    }

    /** Finds a transfer or answers 404. */
    public Transfer findTransfer(String transferId) {
        return transferRepository.findById(transferId)
                .orElseThrow(() -> new ResourceNotFoundException("Transfer", transferId));
    }

    // ------------------------------------------------------------------
    // Logistics actions
    // ------------------------------------------------------------------

    /** PENDING_LOGISTICS -> PICKUP_SCHEDULED. The logistics user is the caller. */
    @Transactional
    public TransferResponse schedulePickup(String transferId, SchedulePickupRequest body) {
        Transfer transfer = findTransfer(transferId);
        checkStatus(transfer, List.of(TransferStatus.PENDING_LOGISTICS), "schedule a pickup");

        LocalDate today = LocalDate.now(clock);
        LocalDate pickupDate = body.getPickupDate();
        if (pickupDate == null) {
            pickupDate = today;
        }
        // Phase 8: a pickup cannot be planned for a day that is already over.
        if (pickupDate.isBefore(today)) {
            throw new BusinessException(InventoryConstants.PICKUP_DATE_IN_PAST_MESSAGE);
        }
        transfer.setLogisticsUserId(CurrentUserHelper.getCurrentUser().getUserId());
        transfer.setVehicleDetails(firstNonEmpty(body.getVehicleDetails(), defaultVehicle));
        transfer.setPickupDate(pickupDate);
        saveWithStatus(transfer, TransferStatus.PICKUP_SCHEDULED);

        auditLogSender.sendAudit(AuditAction.TRANSFER_PICKUP_SCHEDULED, InventoryConstants.AUDIT_ENTITY_TRANSFER,
                transferId, "Pickup of " + transferId + " scheduled for " + pickupDate + " (" + transfer.getVehicleDetails() + ")");
        return responseAssembler.toTransferResponse(transfer);
    }

    /**
     * PENDING_LOGISTICS / PICKUP_SCHEDULED -> IN_TRANSIT.
     * Every asset is checked again (maintenance, calibration, inspection, condition, sanitization),
     * because something may have changed since the allocation.
     */
    @Transactional
    public TransferResponse dispatch(String transferId, String vehicleDetails) {
        Transfer transfer = findTransfer(transferId);
        checkStatus(transfer, TransferStatus.DISPATCHABLE_STATUSES, "dispatch");
        List<EquipmentAsset> assets = transfer.getAllocation().getAssets();
        for (EquipmentAsset asset : assets) {
            checkReadyForDispatch(asset);
        }

        LocalDateTime now = LocalDateTime.now(clock);
        if (transfer.getLogisticsUserId() == null) {
            transfer.setLogisticsUserId(CurrentUserHelper.getCurrentUser().getUserId());
        }
        if (transfer.getPickupDate() == null) {
            transfer.setPickupDate(now.toLocalDate());
        }
        transfer.setVehicleDetails(firstNonEmpty(vehicleDetails, firstNonEmpty(transfer.getVehicleDetails(), defaultVehicle)));
        transfer.setDispatchedAt(now);
        saveWithStatus(transfer, TransferStatus.IN_TRANSIT);
        updateAllocationStatus(transfer, AllocationStatus.IN_TRANSIT);

        for (EquipmentAsset asset : assets) {
            assetMovementService.startTransit(asset, transfer);
        }
        auditLogSender.sendAudit(AuditAction.TRANSFER_DISPATCHED, InventoryConstants.AUDIT_ENTITY_TRANSFER,
                transferId, "Dispatched " + transferId + " from " + placeName(transfer.getSourceHospitalId())
                        + " to " + transfer.getDestinationHospitalId());
        return responseAssembler.toTransferResponse(transfer);
    }

    /** IN_TRANSIT -> DELIVERED. A transport cost above 0 is written as a TRANSPORTATION expense. */
    @Transactional
    public TransferResponse deliver(String transferId, DeliverRequest body) {
        Transfer transfer = findTransfer(transferId);
        checkStatus(transfer, List.of(TransferStatus.IN_TRANSIT), "mark as delivered");

        ReceivingCondition condition = body.getDeliveryCondition();
        if (condition == null) {
            condition = ReceivingCondition.GOOD;
        }
        transfer.setDeliveredAt(LocalDateTime.now(clock));
        transfer.setDeliveryCondition(condition);
        transfer.setTransportCost(body.getTransportCost());
        saveWithStatus(transfer, TransferStatus.DELIVERED);
        updateAllocationStatus(transfer, AllocationStatus.DELIVERED_PENDING_RECEIPT);

        for (EquipmentAsset asset : transfer.getAllocation().getAssets()) {
            assetMovementService.recordDelivered(asset, transfer);
        }
        recordTransportExpense(transfer);
        sendDeliveredMessages(transfer);
        return responseAssembler.toTransferResponse(transfer);
    }

    /**
     * Logistics reports a problem (from PICKUP_SCHEDULED, IN_TRANSIT or DELIVERED). Transfer + allocation -> EXCEPTION.
     *   LOST                -> assets LOST, under investigation.
     *   other, not dispatched -> assets back to AVAILABLE where they are.
     *   other, dispatched     -> assets QUARANTINED in the central warehouse.
     * In every case the units will not arrive, so the request's fulfilled quantity goes back down.
     */
    @Transactional
    public TransferResponse reportException(String transferId, TransferExceptionRequest body) {
        Transfer transfer = findTransfer(transferId);
        checkStatus(transfer, TransferStatus.EXCEPTION_ALLOWED_STATUSES, "report an exception");

        boolean alreadyDispatched = transfer.getStatus() != TransferStatus.PICKUP_SCHEDULED;
        TransferExceptionType exceptionType = body.getExceptionType();
        String reason = body.getReason().trim();
        String notes = "Transfer " + transferId + " exception " + exceptionType + ": " + reason;

        transfer.setExceptionType(exceptionType);
        transfer.setExceptionReason(reason);
        saveWithStatus(transfer, TransferStatus.EXCEPTION);
        updateAllocationStatus(transfer, AllocationStatus.EXCEPTION);

        Allocation allocation = transfer.getAllocation();
        for (EquipmentAsset asset : allocation.getAssets()) {
            moveAssetAfterException(asset, exceptionType, alreadyDispatched, transferId, notes);
        }
        requestProgressUpdater.removeAllocatedUnits(allocation.getRequestId(), allocation.getAssets().size());

        AlertSeverity severity = AlertSeverity.WARNING;
        if (exceptionType == TransferExceptionType.LOST) {
            severity = AlertSeverity.URGENT;
        }
        auditLogSender.sendAudit(AuditAction.TRANSFER_EXCEPTION, InventoryConstants.AUDIT_ENTITY_TRANSFER, transferId, notes);
        notificationSender.sendToRoles(List.of(RoleConstants.INVENTORY_MANAGER), severity,
                "Transfer exception (" + transferId + ")", notes,
                InventoryConstants.LINK_INVENTORY_TRANSFERS, transferId);
        return responseAssembler.toTransferResponse(transfer);
    }

    // ------------------------------------------------------------------
    // Helpers (also used by TransferReceiptService)
    // ------------------------------------------------------------------

    /** 400 when the transfer is not in one of the allowed statuses. */
    public void checkStatus(Transfer transfer, List<TransferStatus> allowedStatuses, String actionName) {
        if (!allowedStatuses.contains(transfer.getStatus())) {
            throw new BusinessException("Cannot " + actionName + " for transfer " + transfer.getTransferId()
                    + " while its status is " + transfer.getStatus());
        }
    }

    public void saveWithStatus(Transfer transfer, TransferStatus newStatus) {
        transfer.setStatus(newStatus);
        transfer.setUpdatedAt(LocalDateTime.now(clock));
        transferRepository.save(transfer);
    }

    public void updateAllocationStatus(Transfer transfer, AllocationStatus newStatus) {
        Allocation allocation = transfer.getAllocation();
        allocation.setStatus(newStatus);
        allocation.setUpdatedAt(LocalDateTime.now(clock));
        allocationRepository.save(allocation);
    }

    private void checkReadyForDispatch(EquipmentAsset asset) {
        if (asset.getOperationalStatus() != OperationalStatus.RESERVED) {
            throw new BusinessException("Dispatch blocked: asset " + asset.getAssetId() + " is "
                    + asset.getOperationalStatus() + ", expected RESERVED");
        }
        List<String> problems = eligibilityService.findReadinessProblems(asset);
        if (!problems.isEmpty()) {
            throw new BusinessException("Dispatch blocked: asset " + asset.getAssetId() + " - " + String.join("; ", problems));
        }
    }

    private void moveAssetAfterException(EquipmentAsset asset,
                                         TransferExceptionType exceptionType,
                                         boolean alreadyDispatched,
                                         String transferId,
                                         String notes) {
        if (exceptionType == TransferExceptionType.LOST) {
            assetMovementService.markLost(asset, transferId, notes);
        } else if (alreadyDispatched) {
            assetMovementService.quarantineAtCentral(asset, AssetEventType.TRANSFER_EXCEPTION, transferId, notes);
        } else {
            assetMovementService.releaseToAvailable(asset, AssetEventType.TRANSFER_EXCEPTION, transferId, notes);
        }
    }

    private void recordTransportExpense(Transfer transfer) {
        BigDecimal transportCost = transfer.getTransportCost();
        if (transportCost == null || transportCost.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        List<EquipmentAsset> assets = transfer.getAllocation().getAssets();
        LocalDateTime now = LocalDateTime.now(clock);

        Expense expense = new Expense();
        expense.setExpenseId(String.format(InventoryConstants.EXPENSE_ID_FORMAT, expenseRepository.getNextExpenseNumber()));
        expense.setExpenseType(ExpenseType.TRANSPORTATION);
        expense.setCostCenter(CostCenter.LOGISTICS_SHARED);
        expense.setAssetId(assets.get(0).getAssetId());
        expense.setHospitalId(transfer.getDestinationHospitalId());
        expense.setTransferId(transfer.getTransferId());
        expense.setAmount(transportCost);
        expense.setCurrency(currency);
        expense.setExpenseDate(now.toLocalDate());
        expense.setDescription("Transport " + placeName(transfer.getSourceHospitalId()) + " -> "
                + transfer.getDestinationHospitalId() + " (" + transfer.getTransferId() + ")");
        expense.setCreatedAt(now);
        expenseRepository.save(expense);
    }

    /** Audit + bell for the receiving Hospital Manager (their hospital) and the Inventory Manager (central). */
    private void sendDeliveredMessages(Transfer transfer) {
        String transferId = transfer.getTransferId();
        String message = transferId + " delivered to " + transfer.getDestinationHospitalId()
                + " (condition " + transfer.getDeliveryCondition() + "). Confirm receipt to update custody.";

        auditLogSender.sendAudit(AuditAction.TRANSFER_DELIVERED, InventoryConstants.AUDIT_ENTITY_TRANSFER, transferId, message);
        notificationSender.sendToHospitalManager(transfer.getDestinationHospitalId(), AlertSeverity.INFO,
                "Delivery arrived (" + transferId + ")", message, InventoryConstants.LINK_HOSPITAL_DELIVERIES, transferId);
        notificationSender.sendToRoles(List.of(RoleConstants.INVENTORY_MANAGER), AlertSeverity.INFO,
                "Delivery arrived (" + transferId + ")", message, InventoryConstants.LINK_INVENTORY_TRANSFERS, transferId);
    }

    private String placeName(String hospitalId) {
        if (hospitalId == null) {
            return InventoryConstants.CENTRAL_WAREHOUSE_NAME;
        }
        return hospitalId;
    }

    private String firstNonEmpty(String preferredValue, String fallbackValue) {
        String cleanValue = emptyToNull(preferredValue);
        if (cleanValue == null) {
            return fallbackValue;
        }
        return cleanValue;
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
