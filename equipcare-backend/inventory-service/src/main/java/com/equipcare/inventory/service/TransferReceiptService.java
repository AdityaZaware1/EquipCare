package com.equipcare.inventory.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.dto.ReceiptRequest;
import com.equipcare.inventory.dto.TransferResponse;
import com.equipcare.inventory.entity.Allocation;
import com.equipcare.inventory.entity.EquipmentAsset;
import com.equipcare.inventory.entity.Transfer;
import com.equipcare.inventory.enums.AlertSeverity;
import com.equipcare.inventory.enums.AllocationStatus;
import com.equipcare.inventory.enums.AuditAction;
import com.equipcare.inventory.enums.ReceivingCondition;
import com.equipcare.inventory.enums.TransferExceptionType;
import com.equipcare.inventory.enums.TransferStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * The destination Hospital Manager confirms (or rejects) a delivered transfer.
 * Port of Engine.confirmHospitalReceipt (shared/core.js).
 *
 *   Accept -> transfer RECEIVED, allocation COMPLETED, assets now belong to the destination hospital (AVAILABLE).
 *   Reject -> transfer + allocation EXCEPTION (DAMAGED), request fulfilled reverted,
 *             assets QUARANTINED at central and marked for the maintenance team.
 */
@Service
public class TransferReceiptService {

    private final TransferService transferService;
    private final AssetMovementService assetMovementService;
    private final RequestProgressUpdater requestProgressUpdater;
    private final SharingResponseAssembler responseAssembler;
    private final HospitalAccessGuard hospitalAccessGuard;
    private final OrgLookupService orgLookupService;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final Clock clock;
    private final String receivingLocationSuffix;

    public TransferReceiptService(TransferService transferService,
                                  AssetMovementService assetMovementService,
                                  RequestProgressUpdater requestProgressUpdater,
                                  SharingResponseAssembler responseAssembler,
                                  HospitalAccessGuard hospitalAccessGuard,
                                  OrgLookupService orgLookupService,
                                  AuditLogSender auditLogSender,
                                  NotificationSender notificationSender,
                                  Clock clock,
                                  @Value("${app.transfer.receiving-location-suffix}") String receivingLocationSuffix) {
        this.transferService = transferService;
        this.assetMovementService = assetMovementService;
        this.requestProgressUpdater = requestProgressUpdater;
        this.responseAssembler = responseAssembler;
        this.hospitalAccessGuard = hospitalAccessGuard;
        this.orgLookupService = orgLookupService;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.clock = clock;
        this.receivingLocationSuffix = receivingLocationSuffix;
    }

    @Transactional
    public TransferResponse confirmReceipt(String transferId, ReceiptRequest body) {
        Transfer transfer = transferService.findTransfer(transferId);
        hospitalAccessGuard.checkOwnHospital(transfer.getDestinationHospitalId(),
                InventoryConstants.OTHER_HOSPITAL_TRANSFER_MESSAGE);
        transferService.checkStatus(transfer, List.of(TransferStatus.DELIVERED), "confirm receipt");

        AuthenticatedUser currentUser = CurrentUserHelper.getCurrentUser();
        transfer.setReceivedAt(LocalDateTime.now(clock));
        transfer.setReceivedBy(currentUser.getUserId());
        transfer.setReceiptNotes(emptyToNull(body.getNotes()));

        if (Boolean.TRUE.equals(body.getAccept())) {
            accept(transfer, body.getReceivingCondition(), currentUser);
        } else {
            reject(transfer, body.getReceivingCondition());
        }
        return responseAssembler.toTransferResponse(transfer);
    }

    private void accept(Transfer transfer, ReceivingCondition condition, AuthenticatedUser currentUser) {
        transfer.setReceivingCondition(condition == null ? ReceivingCondition.GOOD : condition);
        transferService.saveWithStatus(transfer, TransferStatus.RECEIVED);
        transferService.updateAllocationStatus(transfer, AllocationStatus.COMPLETED);

        String destinationHospitalId = transfer.getDestinationHospitalId();
        String locationLabel = orgLookupService.getHospitalCodeOrId(destinationHospitalId) + " " + receivingLocationSuffix;
        String notes = "Custody confirmed by " + currentUser.getFullName() + " (" + transfer.getTransferId() + ")";
        for (EquipmentAsset asset : transfer.getAllocation().getAssets()) {
            assetMovementService.receiveAtHospital(asset, transfer, locationLabel, notes);
        }

        auditLogSender.sendAudit(AuditAction.TRANSFER_RECEIVED, InventoryConstants.AUDIT_ENTITY_TRANSFER,
                transfer.getTransferId(), destinationHospitalId + " confirmed receipt of " + transfer.getTransferId());
    }

    private void reject(Transfer transfer, ReceivingCondition condition) {
        String transferId = transfer.getTransferId();
        String reason = transfer.getReceiptNotes();
        if (reason == null) {
            reason = InventoryConstants.DEFAULT_REJECT_RECEIPT_REASON;
        }

        transfer.setReceivingCondition(condition == null ? ReceivingCondition.DAMAGED : condition);
        transfer.setExceptionType(TransferExceptionType.DAMAGED);
        transfer.setExceptionReason(reason);
        transferService.saveWithStatus(transfer, TransferStatus.EXCEPTION);
        transferService.updateAllocationStatus(transfer, AllocationStatus.EXCEPTION);

        Allocation allocation = transfer.getAllocation();
        String notes = "Rejected on arrival at " + transfer.getDestinationHospitalId() + ": " + reason;
        for (EquipmentAsset asset : allocation.getAssets()) {
            assetMovementService.quarantineAsDamaged(asset, transferId, notes);
        }
        requestProgressUpdater.removeAllocatedUnits(allocation.getRequestId(), allocation.getAssets().size());

        auditLogSender.sendAudit(AuditAction.TRANSFER_REJECTED, InventoryConstants.AUDIT_ENTITY_TRANSFER, transferId, notes);
        notificationSender.sendToRoles(List.of(RoleConstants.INVENTORY_MANAGER, RoleConstants.MAINTENANCE),
                AlertSeverity.URGENT, "Delivery rejected and quarantined (" + transferId + ")", notes,
                InventoryConstants.LINK_INVENTORY_TRANSFERS, transferId);
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
