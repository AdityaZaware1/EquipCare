package com.equipcare.inventory.service;

import com.equipcare.inventory.constants.InventoryConstants;
import com.equipcare.inventory.dto.DashboardAlert;
import com.equipcare.inventory.dto.InventorySummaryResponse;
import com.equipcare.inventory.dto.LogisticsSummaryResponse;
import com.equipcare.inventory.entity.EquipmentRequest;
import com.equipcare.inventory.entity.Transfer;
import com.equipcare.inventory.enums.AlertSeverity;
import com.equipcare.inventory.enums.RequestPriority;
import com.equipcare.inventory.enums.RequestStatus;
import com.equipcare.inventory.enums.TransferStatus;
import com.equipcare.inventory.repository.EquipmentRequestRepository;
import com.equipcare.inventory.repository.TransferRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Request and transfer numbers for the dashboards (the sharing part of Engine.getDashboardAlerts):
 * - extra counts and alerts on /dashboard/summary (added by InventoryDashboardService),
 * - the logistics dashboard (/dashboard/logistics-summary).
 */
@Service
public class SharingDashboardService {

    private final EquipmentRequestRepository requestRepository;
    private final TransferRepository transferRepository;
    private final SharingResponseAssembler responseAssembler;
    private final int recentTransferLimit;

    public SharingDashboardService(EquipmentRequestRepository requestRepository,
                                   TransferRepository transferRepository,
                                   SharingResponseAssembler responseAssembler,
                                   @Value("${app.transfer.recent-transfer-limit}") int recentTransferLimit) {
        this.requestRepository = requestRepository;
        this.transferRepository = transferRepository;
        this.responseAssembler = responseAssembler;
        this.recentTransferLimit = recentTransferLimit;
    }

    /**
     * Fills the 4 sharing counts on the summary and adds the request / transfer alerts.
     * @param hospitalId null = all hospitals, otherwise only that hospital (requests it made, transfers coming to it)
     */
    public void addSharingNumbers(InventorySummaryResponse summary,
                                  List<DashboardAlert> alerts,
                                  String hospitalId,
                                  boolean forHospitalManager) {
        addRequestNumbers(summary, alerts, hospitalId, forHospitalManager);
        addTransferNumbers(summary, alerts, hospitalId, forHospitalManager);
    }

    private void addRequestNumbers(InventorySummaryResponse summary,
                                   List<DashboardAlert> alerts,
                                   String hospitalId,
                                   boolean forHospitalManager) {
        List<EquipmentRequest> requests;
        if (hospitalId == null) {
            requests = requestRepository.findAllByOrderByCreatedAtDescRequestIdDesc();
        } else {
            requests = requestRepository.findByHospitalIdOrderByCreatedAtDescRequestIdDesc(hospitalId);
        }

        long openCount = 0;
        long urgentCount = 0;
        for (EquipmentRequest request : requests) {
            if (!RequestStatus.OPEN_STATUSES.contains(request.getStatus())) {
                continue;
            }
            openCount++;
            if (request.getPriority() == RequestPriority.URGENT) {
                urgentCount++;
            }
            if (request.getPriority() != RequestPriority.NORMAL) {
                alerts.add(buildRequestAlert(request, forHospitalManager));
            }
        }
        summary.setOpenRequestCount(openCount);
        summary.setUrgentRequestCount(urgentCount);
    }

    private void addTransferNumbers(InventorySummaryResponse summary,
                                    List<DashboardAlert> alerts,
                                    String hospitalId,
                                    boolean forHospitalManager) {
        List<Transfer> transfers;
        if (hospitalId == null) {
            transfers = transferRepository.findAllByOrderByCreatedAtDescTransferIdDesc();
        } else {
            transfers = transferRepository.findByDestinationHospitalIdOrderByCreatedAtDescTransferIdDesc(hospitalId);
        }

        long activeCount = 0;
        long awaitingReceiptCount = 0;
        for (Transfer transfer : transfers) {
            if (TransferStatus.ACTIVE_STATUSES.contains(transfer.getStatus())) {
                activeCount++;
            }
            if (transfer.getStatus() == TransferStatus.DELIVERED) {
                awaitingReceiptCount++;
                alerts.add(buildAwaitingReceiptAlert(transfer, forHospitalManager));
            }
        }
        summary.setActiveTransferCount(activeCount);
        summary.setAwaitingReceiptCount(awaitingReceiptCount);
    }

    /** URGENT request = URGENT alert, HIGH request = WARNING alert. */
    private DashboardAlert buildRequestAlert(EquipmentRequest request, boolean forHospitalManager) {
        AlertSeverity severity = AlertSeverity.WARNING;
        if (request.getPriority() == RequestPriority.URGENT) {
            severity = AlertSeverity.URGENT;
        }
        String linkPath = InventoryConstants.LINK_INVENTORY_REQUEST_DETAIL + request.getRequestId();
        if (forHospitalManager) {
            linkPath = InventoryConstants.LINK_HOSPITAL_REQUESTS;
        }
        String title = request.getPriority() + " request " + request.getRequestId() + " (" + request.getHospitalId() + ")";
        String detail = request.getModel().getEquipmentName() + " (Qty: " + request.getRemainingQuantity() + " left)";
        return new DashboardAlert(severity, title, detail, linkPath);
    }

    private DashboardAlert buildAwaitingReceiptAlert(Transfer transfer, boolean forHospitalManager) {
        String linkPath = InventoryConstants.LINK_INVENTORY_TRANSFERS;
        if (forHospitalManager) {
            linkPath = InventoryConstants.LINK_HOSPITAL_DELIVERIES;
        }
        String detail = transfer.getTransferId() + " delivered to " + transfer.getDestinationHospitalId()
                + ", waiting for receipt confirmation";
        return new DashboardAlert(AlertSeverity.WARNING, "Delivery awaiting receipt", detail, linkPath);
    }

    /** Counts per transfer status + the most recently changed transfers (logistics dashboard). */
    @Transactional(readOnly = true)
    public LogisticsSummaryResponse getLogisticsSummary() {
        List<Transfer> transfers = transferRepository.findAllByOrderByUpdatedAtDescTransferIdDesc();

        LogisticsSummaryResponse summary = new LogisticsSummaryResponse();
        List<Transfer> recentTransfers = new ArrayList<>();
        for (Transfer transfer : transfers) {
            countTransfer(summary, transfer.getStatus());
            if (recentTransfers.size() < recentTransferLimit) {
                recentTransfers.add(transfer);
            }
        }
        summary.setRecentTransfers(responseAssembler.toTransferResponses(recentTransfers));
        return summary;
    }

    private void countTransfer(LogisticsSummaryResponse summary, TransferStatus status) {
        switch (status) {
            case PENDING_LOGISTICS:
                summary.setPendingLogistics(summary.getPendingLogistics() + 1);
                break;
            case PICKUP_SCHEDULED:
                summary.setPickupScheduled(summary.getPickupScheduled() + 1);
                break;
            case IN_TRANSIT:
                summary.setInTransit(summary.getInTransit() + 1);
                break;
            case DELIVERED:
                summary.setDeliveredAwaitingReceipt(summary.getDeliveredAwaitingReceipt() + 1);
                break;
            case EXCEPTION:
                summary.setExceptions(summary.getExceptions() + 1);
                break;
            default:
                // RECEIVED and CANCELLED are finished and not counted here.
                break;
        }
    }
}
