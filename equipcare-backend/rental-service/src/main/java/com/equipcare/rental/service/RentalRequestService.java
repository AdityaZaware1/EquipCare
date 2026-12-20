package com.equipcare.rental.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ForbiddenException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.rental.constants.RentalConstants;
import com.equipcare.rental.dto.CreateRentalRequestRequest;
import com.equipcare.rental.dto.RentalAssetView;
import com.equipcare.rental.dto.RentalRequestResponse;
import com.equipcare.rental.entity.CatalogItem;
import com.equipcare.rental.entity.RentalRequest;
import com.equipcare.rental.enums.AlertSeverity;
import com.equipcare.rental.enums.AuditAction;
import com.equipcare.rental.enums.RentalRequestStatus;
import com.equipcare.rental.repository.CartItemRepository;
import com.equipcare.rental.repository.CatalogItemRepository;
import com.equipcare.rental.repository.RentalRequestRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * The External Renter submits and cancels rental requests
 * (port of submitRentalRequest and cancelRentalRequest in shared/rental-ui.js).
 *
 * Submitting reserves the device IMMEDIATELY (catalog item + inventory asset), so two renters can never
 * book the same device. Everything runs in ONE transaction: if inventory-service refuses, nothing is saved.
 */
@Service
public class RentalRequestService {

    private final RentalRequestRepository requestRepository;
    private final CatalogItemRepository catalogItemRepository;
    private final CartItemRepository cartItemRepository;
    private final InventoryGateway inventoryGateway;
    private final BookabilityChecker bookabilityChecker;
    private final RentalPeriodCalculator periodCalculator;
    private final CatalogHoldService catalogHoldService;
    private final RentalResponseAssembler responseAssembler;
    private final RentalAccessGuard accessGuard;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final Clock clock;
    private final int maxPendingPerRenter;

    public RentalRequestService(RentalRequestRepository requestRepository,
                                CatalogItemRepository catalogItemRepository,
                                CartItemRepository cartItemRepository,
                                InventoryGateway inventoryGateway,
                                BookabilityChecker bookabilityChecker,
                                RentalPeriodCalculator periodCalculator,
                                CatalogHoldService catalogHoldService,
                                RentalResponseAssembler responseAssembler,
                                RentalAccessGuard accessGuard,
                                AuditLogSender auditLogSender,
                                NotificationSender notificationSender,
                                Clock clock,
                                @Value("${app.rental.max-pending-per-renter}") int maxPendingPerRenter) {
        this.requestRepository = requestRepository;
        this.catalogItemRepository = catalogItemRepository;
        this.cartItemRepository = cartItemRepository;
        this.inventoryGateway = inventoryGateway;
        this.bookabilityChecker = bookabilityChecker;
        this.periodCalculator = periodCalculator;
        this.catalogHoldService = catalogHoldService;
        this.responseAssembler = responseAssembler;
        this.accessGuard = accessGuard;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.clock = clock;
        this.maxPendingPerRenter = maxPendingPerRenter;
    }

    @Transactional
    public RentalRequestResponse submitRequest(CreateRentalRequestRequest body) {
        AuthenticatedUser renter = accessGuard.currentUser();
        // Row lock: a second renter submitting for the same item waits here, then sees RESERVED.
        CatalogItem item = catalogItemRepository.findByIdForUpdate(body.getCatalogItemId())
                .orElseThrow(() -> new ResourceNotFoundException("Catalog item", body.getCatalogItemId()));
        int durationDays = periodCalculator.validateAndCountDays(item, body.getStartDate(), body.getEndDate());
        checkDeliveryAddress(item, body.getDeliveryAddress());
        checkPendingLimit(renter.getUserId());
        checkBookableNow(item);

        RentalRequest request = buildRequest(body, item, renter, durationDays);
        requestRepository.saveAndFlush(request);
        catalogHoldService.placeHold(item, request.getRequestId());
        // Fixes prototype bug #14: the requested item leaves the cart.
        cartItemRepository.deleteByUserIdAndCatalogItemId(renter.getUserId(), item.getCatalogItemId());

        auditLogSender.sendAudit(AuditAction.RENTAL_REQUESTED, RentalConstants.AUDIT_ENTITY_RENTAL_REQUEST,
                request.getRequestId(), request.getRenterId() + " requested " + item.getCatalogItemId()
                        + " (" + item.getDisplayName() + ") for " + durationDays + " day(s)");
        notificationSender.sendToHospitalManager(item.getHospitalId(), AlertSeverity.INFO,
                "New rental request " + request.getRequestId() + " (" + item.getDisplayName() + ")",
                request.getFacilityName() + " requested " + item.getDisplayName() + " (" + item.getAssetId()
                        + ") for " + durationDays + " day(s), " + request.getStartDate() + " to " + request.getEndDate() + ".",
                RentalConstants.LINK_HOSPITAL_RENTAL_REQUESTS, request.getRequestId());
        return responseAssembler.toRequestResponse(request);
    }

    /** Only the renter who made it, only while PENDING. The device becomes AVAILABLE again. */
    @Transactional
    public RentalRequestResponse cancelRequest(String requestId, String reason) {
        RentalRequest request = requestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Rental request", requestId));
        if (!accessGuard.currentUserId().equals(request.getRenterId())) {
            throw new ForbiddenException(RentalConstants.NOT_OWN_REQUEST_MESSAGE);
        }
        checkPending(request);

        catalogHoldService.releaseHold(request.getCatalogItemId(), requestId);
        LocalDateTime now = LocalDateTime.now(clock);
        request.setStatus(RentalRequestStatus.CANCELLED);
        request.setDecisionNotes(emptyToNull(reason));
        request.setDecidedBy(request.getRenterId());
        request.setDecidedAt(now);
        request.setUpdatedAt(now);
        requestRepository.save(request);

        auditLogSender.sendAudit(AuditAction.RENTAL_CANCELLED, RentalConstants.AUDIT_ENTITY_RENTAL_REQUEST,
                requestId, request.getRenterId() + " cancelled " + requestId);
        notificationSender.sendToHospitalManager(request.getHospitalId(), AlertSeverity.INFO,
                "Rental request " + requestId + " cancelled",
                request.getFacilityName() + " cancelled rental request " + requestId + ". The equipment is free again.",
                RentalConstants.LINK_HOSPITAL_RENTAL_REQUESTS, requestId);
        return responseAssembler.toRequestResponse(request);
    }

    /** 400 when a request is no longer PENDING (shared with RentalDecisionService). */
    public static void checkPending(RentalRequest request) {
        if (request.getStatus() != RentalRequestStatus.PENDING) {
            throw new BusinessException(String.format(RentalConstants.NOT_PENDING_MESSAGE,
                    request.getRequestId(), request.getStatus()));
        }
    }

    /** The address is only needed when the hospital delivers the device. */
    private void checkDeliveryAddress(CatalogItem item, String deliveryAddress) {
        if (item.isDeliveryAvailable() && emptyToNull(deliveryAddress) == null) {
            throw new BusinessException(RentalConstants.DELIVERY_ADDRESS_REQUIRED_MESSAGE);
        }
    }

    private void checkPendingLimit(String renterId) {
        long pendingCount = requestRepository.countByRenterIdAndStatus(renterId, RentalRequestStatus.PENDING);
        if (pendingCount >= maxPendingPerRenter) {
            throw new BusinessException(String.format(RentalConstants.MAX_PENDING_MESSAGE, pendingCount));
        }
    }

    /** Re-checks readiness LIVE from inventory-service (400 with the reasons, 503 if inventory is down). */
    private void checkBookableNow(CatalogItem item) {
        RentalAssetView asset = inventoryGateway.getRentalPoolAsset(item.getAssetId());
        List<String> reasons = bookabilityChecker.findNotBookableReasons(item, asset, true);
        if (!reasons.isEmpty()) {
            throw new BusinessException(RentalConstants.NOT_BOOKABLE_MESSAGE + String.join("; ", reasons));
        }
    }

    private RentalRequest buildRequest(CreateRentalRequestRequest body, CatalogItem item,
                                       AuthenticatedUser renter, int durationDays) {
        LocalDateTime now = LocalDateTime.now(clock);
        RentalRequest request = new RentalRequest();
        request.setRequestId(String.format(RentalConstants.RENTAL_REQUEST_ID_FORMAT,
                requestRepository.getNextRequestNumber()));
        request.setContractNo(String.format(RentalConstants.CONTRACT_NO_FORMAT,
                requestRepository.getNextContractNumber()));
        request.setRenterId(renter.getUserId());
        request.setRenterName(renter.getFullName());
        request.setCatalogItemId(item.getCatalogItemId());
        request.setAssetId(item.getAssetId());
        request.setHospitalId(item.getHospitalId());
        request.setFacilityName(facilityNameOrRenterName(body.getFacilityName(), renter));
        request.setDeliveryAddress(emptyToNull(body.getDeliveryAddress()));
        request.setStartDate(body.getStartDate());
        request.setEndDate(body.getEndDate());
        request.setDurationDays(durationDays);
        // Snapshots: later changes to the catalog item never change this request.
        request.setDailyRate(item.getDailyRate());
        request.setSecurityDeposit(item.getSecurityDeposit());
        request.setRentalCost(periodCalculator.calculateRentalCost(item.getDailyRate(), durationDays));
        request.setStatus(RentalRequestStatus.PENDING);
        request.setNotes(emptyToNull(body.getNotes()));
        request.setCreatedAt(now);
        request.setUpdatedAt(now);
        return request;
    }

    private String facilityNameOrRenterName(String facilityName, AuthenticatedUser renter) {
        String cleanName = emptyToNull(facilityName);
        if (cleanName == null) {
            return renter.getFullName();
        }
        return cleanName;
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
