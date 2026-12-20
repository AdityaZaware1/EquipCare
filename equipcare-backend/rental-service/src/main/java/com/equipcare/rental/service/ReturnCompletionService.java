package com.equipcare.rental.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.rental.constants.RentalConstants;
import com.equipcare.rental.dto.RentalAssetView;
import com.equipcare.rental.dto.ReturnResponse;
import com.equipcare.rental.entity.CatalogItem;
import com.equipcare.rental.entity.Rental;
import com.equipcare.rental.entity.ReturnRequest;
import com.equipcare.rental.enums.AlertSeverity;
import com.equipcare.rental.enums.AuditAction;
import com.equipcare.rental.enums.CatalogStatus;
import com.equipcare.rental.enums.RentalStatus;
import com.equipcare.rental.enums.ReturnStatus;
import com.equipcare.rental.repository.CatalogItemRepository;
import com.equipcare.rental.repository.RentalRepository;
import com.equipcare.rental.repository.ReturnRequestRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Finishes a return once the device is ready again (port of markReturnedUnitAvailable in shared/rental-ui.js):
 * return RETURNED, rental RETURNED, catalog AVAILABLE.
 *
 * Two ways in:
 *   - automatically: inventory-service calls POST /internal/assets/{assetId}/ready after the last check
 *     (maintenance certified + sanitized) made the asset AVAILABLE;
 *   - by hand: the owning Hospital Manager's "Complete return" button (fallback if the automatic call failed).
 * "Ready" = the Phase 5 bookable rules on the live asset, ignoring the catalog status.
 */
@Service
public class ReturnCompletionService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReturnCompletionService.class);
    private static final String REASON_SEPARATOR = "; ";

    private final ReturnRequestRepository returnRepository;
    private final RentalRepository rentalRepository;
    private final CatalogItemRepository catalogItemRepository;
    private final InventoryGateway inventoryGateway;
    private final BookabilityChecker bookabilityChecker;
    private final ReturnResponseAssembler responseAssembler;
    private final RentalAccessGuard accessGuard;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final Clock clock;

    public ReturnCompletionService(ReturnRequestRepository returnRepository,
                                   RentalRepository rentalRepository,
                                   CatalogItemRepository catalogItemRepository,
                                   InventoryGateway inventoryGateway,
                                   BookabilityChecker bookabilityChecker,
                                   ReturnResponseAssembler responseAssembler,
                                   RentalAccessGuard accessGuard,
                                   AuditLogSender auditLogSender,
                                   NotificationSender notificationSender,
                                   Clock clock) {
        this.returnRepository = returnRepository;
        this.rentalRepository = rentalRepository;
        this.catalogItemRepository = catalogItemRepository;
        this.inventoryGateway = inventoryGateway;
        this.bookabilityChecker = bookabilityChecker;
        this.responseAssembler = responseAssembler;
        this.accessGuard = accessGuard;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.clock = clock;
    }

    /** The Hospital Manager's button. 400 with the readiness reasons while the device is not ready. */
    @Transactional
    public ReturnResponse completeByHospitalManager(String returnId) {
        ReturnRequest returnRequest = findReturnForUpdate(returnId);
        accessGuard.checkOwnHospital(returnRequest.getHospitalId(), RentalConstants.OTHER_HOSPITAL_RETURN_MESSAGE);
        RentalStateChecks.checkReturnStatus(returnRequest, ReturnStatus.PENDING_CHECKS, "completed");
        List<String> reasons = findNotReadyReasons(returnRequest.getAssetId());
        if (!reasons.isEmpty()) {
            throw new BusinessException(RentalConstants.NOT_READY_MESSAGE + String.join(REASON_SEPARATOR, reasons));
        }
        finishReturn(returnRequest);
        return responseAssembler.toReturnResponse(returnRequest);
    }

    /**
     * The hook from inventory-service. If the asset belongs to a return in PENDING_CHECKS and is ready,
     * finish that return; otherwise do nothing (a normal asset becoming AVAILABLE is not our business).
     */
    @Transactional
    public void completeWhenAssetReady(String assetId) {
        List<ReturnRequest> returnsInChecks = returnRepository.findByAssetIdAndStatus(assetId, ReturnStatus.PENDING_CHECKS);
        for (ReturnRequest candidate : returnsInChecks) {
            ReturnRequest returnRequest = findReturnForUpdate(candidate.getReturnId());
            if (returnRequest.getStatus() != ReturnStatus.PENDING_CHECKS) {
                continue;
            }
            List<String> reasons = findNotReadyReasons(assetId);
            if (!reasons.isEmpty()) {
                LOGGER.info("Asset {} is not ready yet for return {}: {}", assetId, returnRequest.getReturnId(), reasons);
                return;
            }
            finishReturn(returnRequest);
        }
    }

    private List<String> findNotReadyReasons(String assetId) {
        RentalAssetView asset = inventoryGateway.getRentalPoolAsset(assetId);
        return bookabilityChecker.findAssetNotReadyReasons(asset);
    }

    private void finishReturn(ReturnRequest returnRequest) {
        Rental rental = rentalRepository.findByIdForUpdate(returnRequest.getRentalId())
                .orElseThrow(() -> new ResourceNotFoundException("Rental", returnRequest.getRentalId()));
        LocalDateTime now = LocalDateTime.now(clock);
        returnRequest.setStatus(ReturnStatus.RETURNED);
        returnRequest.setCompletedAt(now);
        returnRequest.setUpdatedAt(now);
        returnRepository.save(returnRequest);
        rental.setStatus(RentalStatus.RETURNED);
        rental.setUpdatedAt(now);
        rentalRepository.save(rental);
        CatalogItem item = catalogItemRepository.findByIdForUpdate(rental.getCatalogItemId())
                .orElseThrow(() -> new ResourceNotFoundException("Catalog item", rental.getCatalogItemId()));
        item.setCatalogStatus(CatalogStatus.AVAILABLE);
        item.setUpdatedAt(now);
        catalogItemRepository.save(item);

        String returnId = returnRequest.getReturnId();
        auditLogSender.sendAudit(AuditAction.RETURN_COMPLETED, RentalConstants.AUDIT_ENTITY_RETURN, returnId,
                returnId + " completed: rental " + rental.getRentalId() + " RETURNED, " + item.getCatalogItemId()
                        + " available again");
        notificationSender.sendToRenter(rental.getRenterId(), AlertSeverity.INFO,
                "Rental " + rental.getRentalId() + " is closed",
                "The returned equipment passed its checks. Your rental " + rental.getRentalId() + " is complete.",
                RentalConstants.LINK_RENTER_RENTALS, returnId);
        notificationSender.sendToHospitalManager(rental.getHospitalId(), AlertSeverity.INFO,
                rental.getAssetId() + " is available for rent again",
                "Return " + returnId + " is complete; catalog item " + item.getCatalogItemId() + " is AVAILABLE.",
                RentalConstants.LINK_HOSPITAL_RETURNS, returnId);
    }

    private ReturnRequest findReturnForUpdate(String returnId) {
        return returnRepository.findByIdForUpdate(returnId)
                .orElseThrow(() -> new ResourceNotFoundException("Return", returnId));
    }
}
