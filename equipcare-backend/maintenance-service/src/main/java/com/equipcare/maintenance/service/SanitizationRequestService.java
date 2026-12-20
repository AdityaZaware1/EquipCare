package com.equipcare.maintenance.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.maintenance.constants.MaintenanceConstants;
import com.equipcare.maintenance.dto.AssetSummary;
import com.equipcare.maintenance.dto.CreateSanitizationRequestRequest;
import com.equipcare.maintenance.dto.InternalSanitizationRequest;
import com.equipcare.maintenance.dto.RentalPoolAssetSummary;
import com.equipcare.maintenance.dto.RentalSummary;
import com.equipcare.maintenance.dto.SanitizationRequestResponse;
import com.equipcare.maintenance.entity.SanitizationRequest;
import com.equipcare.maintenance.enums.AlertSeverity;
import com.equipcare.maintenance.enums.AuditAction;
import com.equipcare.maintenance.enums.SanitizationRequestStatus;
import com.equipcare.maintenance.enums.SanitizationSource;
import com.equipcare.maintenance.mapper.SanitizationMapper;
import com.equipcare.maintenance.repository.SanitizationRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Sanitization requests ("please clean this asset"): list, raise (Hospital Manager), and the internal
 * POST_USE request that inventory-service opens after "release for sanitization".
 * Raising a request does NOT change the asset's status.
 */
@Service
public class SanitizationRequestService {

    private final SanitizationRequestRepository requestRepository;
    private final InventoryGateway inventoryGateway;
    private final HospitalAccessGuard hospitalAccessGuard;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final RenterRentalChecker renterRentalChecker;
    private final Clock clock;

    public SanitizationRequestService(SanitizationRequestRepository requestRepository,
                                      InventoryGateway inventoryGateway,
                                      HospitalAccessGuard hospitalAccessGuard,
                                      AuditLogSender auditLogSender,
                                      NotificationSender notificationSender,
                                      RenterRentalChecker renterRentalChecker,
                                      Clock clock) {
        this.requestRepository = requestRepository;
        this.inventoryGateway = inventoryGateway;
        this.hospitalAccessGuard = hospitalAccessGuard;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.renterRentalChecker = renterRentalChecker;
        this.clock = clock;
    }

    /** Newest first; status optional. A Hospital Manager only sees their own hospital, a renter only own requests. */
    @Transactional(readOnly = true)
    public List<SanitizationRequestResponse> listRequests(SanitizationRequestStatus status) {
        List<SanitizationRequest> requests;
        if (status == null) {
            requests = requestRepository.findAllByOrderByCreatedAtDescRequestIdDesc();
        } else {
            requests = requestRepository.findByStatusOrderByCreatedAtDescRequestIdDesc(status);
        }
        List<SanitizationRequestResponse> responses = new ArrayList<>();
        for (SanitizationRequest request : requests) {
            if (canSee(request)) {
                responses.add(SanitizationMapper.toResponse(request));
            }
        }
        return responses;
    }

    @Transactional
    public SanitizationRequestResponse createRequest(CreateSanitizationRequestRequest body) {
        checkPreferredDateNotInPast(body.getPreferredDate());
        if (hospitalAccessGuard.isExternalRenter()) {
            return createRenterRequest(body);
        }
        AssetSummary asset = inventoryGateway.getWorkableAsset(body.getAssetId());
        hospitalAccessGuard.checkOwnHospital(asset.getCurrentHospitalId());

        SanitizationRequest request = newRequest(asset.getAssetId(), asset.getCurrentHospitalId(),
                SanitizationSource.HOSPITAL_MANAGER, body.getReason());
        request.setEquipmentName(asset.getEquipmentName());
        request.setSerialNumber(asset.getSerialNumber());
        request.setPreferredDate(body.getPreferredDate());
        request.setNotes(emptyToNull(body.getNotes()));
        requestRepository.save(request);
        sendRequestedMessages(request, request.getHospitalId());
        return SanitizationMapper.toResponse(request);
    }

    /** Phase 6: a renter asks for a device of their own ACTIVE rental to be cleaned (no asset status change). */
    private SanitizationRequestResponse createRenterRequest(CreateSanitizationRequestRequest body) {
        RentalSummary rental = renterRentalChecker.findOwnActiveRental(body.getAssetId(), body.getRentalId());
        RentalPoolAssetSummary asset = inventoryGateway.getRentalPoolAsset(body.getAssetId());

        SanitizationRequest request = newRequest(asset.getAssetId(), asset.getHospitalId(),
                SanitizationSource.RENTER, body.getReason());
        request.setEquipmentName(asset.getModelName());
        request.setSerialNumber(asset.getSerialNumber());
        request.setRentalId(rental.getRentalId());
        request.setPreferredDate(body.getPreferredDate());
        request.setNotes(emptyToNull(body.getNotes()));
        requestRepository.save(request);
        sendRequestedMessages(request, "Renter " + request.getRaisedByUserId() + " (rental " + rental.getRentalId() + ")");
        return SanitizationMapper.toResponse(request);
    }

    /** Sanitization is a central team: the notification goes to the role only, never to a hospital. */
    private void sendRequestedMessages(SanitizationRequest request, String requestedByText) {
        auditLogSender.sendAudit(AuditAction.SANITIZATION_REQUESTED,
                MaintenanceConstants.AUDIT_ENTITY_SANITIZATION_REQUEST, request.getRequestId(),
                requestedByText + " requested sanitization of " + request.getAssetId());
        notificationSender.sendToRoles(List.of(RoleConstants.SANITIZATION), AlertSeverity.INFO,
                "Sanitization requested (" + request.getAssetId() + ")",
                requestedByText + " asked for " + request.getAssetId() + " (" + request.getEquipmentName()
                        + ") to be sanitized: " + request.getReason(),
                MaintenanceConstants.LINK_SANITIZATION_QUEUE, request.getRequestId());
    }

    private boolean canSee(SanitizationRequest request) {
        if (hospitalAccessGuard.isExternalRenter()) {
            return Objects.equals(CurrentUserHelper.getCurrentUser().getUserId(), request.getRaisedByUserId());
        }
        return hospitalAccessGuard.canSeeHospital(request.getHospitalId());
    }

    /**
     * Called by inventory-service after "release for sanitization". inventory-service already notified
     * the sanitization team, so no notification here. Snapshots come in the body; if missing we ask inventory.
     */
    @Transactional
    public SanitizationRequestResponse createInternalRequest(InternalSanitizationRequest body) {
        String equipmentName = body.getEquipmentName();
        String serialNumber = body.getSerialNumber();
        String hospitalId = emptyToNull(body.getHospitalId());
        if (equipmentName == null) {
            AssetSummary asset = inventoryGateway.getAsset(body.getAssetId());
            equipmentName = asset.getEquipmentName();
            serialNumber = asset.getSerialNumber();
            hospitalId = asset.getCurrentHospitalId();
        }
        hospitalAccessGuard.checkOwnHospital(hospitalId);

        SanitizationRequest request = newRequest(body.getAssetId(), hospitalId, SanitizationSource.POST_USE,
                body.getReason());
        request.setEquipmentName(equipmentName);
        request.setSerialNumber(serialNumber);
        requestRepository.save(request);

        auditLogSender.sendAudit(AuditAction.SANITIZATION_REQUESTED,
                MaintenanceConstants.AUDIT_ENTITY_SANITIZATION_REQUEST, request.getRequestId(),
                "Post-use sanitization request for " + request.getAssetId());
        return SanitizationMapper.toResponse(request);
    }

    /**
     * Phase 6, post-return checks: one PENDING request per return. Reuses the request already made for this
     * rental, or any PENDING request of the asset, so a retry never creates a second one.
     */
    public SanitizationRequest findOrCreatePostReturnRequest(AssetSummary asset, String rentalId, String reason) {
        List<SanitizationRequest> pendingRequests = requestRepository.findByAssetIdAndStatus(asset.getAssetId(),
                SanitizationRequestStatus.PENDING);
        if (!pendingRequests.isEmpty()) {
            return pendingRequests.get(0);
        }
        SanitizationRequest request = newRequest(asset.getAssetId(), asset.getCurrentHospitalId(),
                SanitizationSource.POST_RETURN, reason);
        request.setEquipmentName(asset.getEquipmentName());
        request.setSerialNumber(asset.getSerialNumber());
        request.setRentalId(rentalId);
        requestRepository.save(request);
        auditLogSender.sendAudit(AuditAction.SANITIZATION_REQUESTED,
                MaintenanceConstants.AUDIT_ENTITY_SANITIZATION_REQUEST, request.getRequestId(),
                "Post-return sanitization request for " + request.getAssetId() + " (rental " + rentalId + ")");
        return request;
    }

    /** Phase 8: the preferred cleaning date is optional, but it cannot be a day that is already over. */
    private void checkPreferredDateNotInPast(LocalDate preferredDate) {
        if (preferredDate != null && preferredDate.isBefore(LocalDate.now(clock))) {
            throw new BusinessException(MaintenanceConstants.PREFERRED_DATE_IN_PAST_MESSAGE);
        }
    }

    private SanitizationRequest newRequest(String assetId, String hospitalId, SanitizationSource source,
                                           String reason) {
        SanitizationRequest request = new SanitizationRequest();
        request.setRequestId(String.format(MaintenanceConstants.SANITIZATION_REQUEST_ID_FORMAT,
                requestRepository.getNextRequestNumber()));
        request.setAssetId(assetId);
        request.setHospitalId(hospitalId);
        request.setSource(source);
        request.setRaisedByUserId(CurrentUserHelper.getCurrentUser().getUserId());
        request.setReason(emptyToNull(reason));
        request.setStatus(SanitizationRequestStatus.PENDING);
        request.setCreatedAt(LocalDateTime.now(clock));
        return request;
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
