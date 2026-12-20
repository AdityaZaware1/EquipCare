package com.equipcare.maintenance.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.maintenance.constants.MaintenanceConstants;
import com.equipcare.maintenance.dto.AssetSummary;
import com.equipcare.maintenance.dto.ReadinessUpdateRequest;
import com.equipcare.maintenance.dto.SanitizationRecordResponse;
import com.equipcare.maintenance.dto.SanitizeAssetRequest;
import com.equipcare.maintenance.entity.SanitizationRecord;
import com.equipcare.maintenance.entity.SanitizationRequest;
import com.equipcare.maintenance.enums.AlertSeverity;
import com.equipcare.maintenance.enums.AuditAction;
import com.equipcare.maintenance.enums.ReadinessCheckType;
import com.equipcare.maintenance.enums.SanitizationRequestStatus;
import com.equipcare.maintenance.mapper.SanitizationMapper;
import com.equipcare.maintenance.repository.SanitizationRecordRepository;
import com.equipcare.maintenance.repository.SanitizationRequestRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * The sanitization team cleans an asset and issues a certificate (port of recordSanitizationOutcome in
 * shared/core.js and performSanitization in shared/rental-ui.js).
 *
 * In ONE transaction: certificate SAN-xxxxxx from a sequence, the request(s) completed, and inventory-service
 * told "certified clean". If inventory-service fails, everything is rolled back (503).
 */
@Service
public class SanitizationService {

    private final SanitizationRecordRepository recordRepository;
    private final SanitizationRequestRepository requestRepository;
    private final InventoryGateway inventoryGateway;
    private final HospitalAccessGuard hospitalAccessGuard;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final Clock clock;
    private final String defaultProtocol;

    public SanitizationService(SanitizationRecordRepository recordRepository,
                               SanitizationRequestRepository requestRepository,
                               InventoryGateway inventoryGateway,
                               HospitalAccessGuard hospitalAccessGuard,
                               AuditLogSender auditLogSender,
                               NotificationSender notificationSender,
                               Clock clock,
                               @Value("${app.sanitization.default-protocol}") String defaultProtocol) {
        this.recordRepository = recordRepository;
        this.requestRepository = requestRepository;
        this.inventoryGateway = inventoryGateway;
        this.hospitalAccessGuard = hospitalAccessGuard;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.clock = clock;
        this.defaultProtocol = defaultProtocol;
    }

    @Transactional
    public SanitizationRecordResponse sanitizeAsset(String assetId, SanitizeAssetRequest body) {
        AssetSummary asset = inventoryGateway.getWorkableAsset(assetId);
        List<SanitizationRequest> requestsToComplete = findRequestsToComplete(assetId, emptyToNull(body.getRequestId()));

        SanitizationRecord record = buildRecord(asset, body, requestsToComplete);
        recordRepository.saveAndFlush(record);
        completeRequests(requestsToComplete, record);

        String condition = null;
        if (body.getCondition() != null) {
            condition = body.getCondition().name();
        }
        AssetSummary updatedAsset = inventoryGateway.updateReadiness(assetId, ReadinessUpdateRequest.builder()
                .checkType(ReadinessCheckType.SANITIZATION)
                .condition(condition)
                .referenceId(record.getCertificateNo())
                .notes("Sanitized (" + record.getProtocol() + ")")
                .build());

        reportSanitization(record, updatedAsset.getOperationalStatus());
        return SanitizationMapper.toResponse(record);
    }

    /** Certificates newest first; ?assetId= optional; a Hospital Manager only sees their own hospital. */
    @Transactional(readOnly = true)
    public List<SanitizationRecordResponse> listCertificates(String assetId) {
        String cleanAssetId = emptyToNull(assetId);
        List<SanitizationRecordResponse> responses = new ArrayList<>();
        for (SanitizationRecord record : recordRepository.findAllByOrderByPerformedAtDescSanitizationIdDesc()) {
            boolean assetMatches = cleanAssetId == null || cleanAssetId.equals(record.getAssetId());
            if (assetMatches && hospitalAccessGuard.canSeeHospital(record.getHospitalId())) {
                responses.add(SanitizationMapper.toResponse(record));
            }
        }
        return responses;
    }

    /**
     * The given request (must be PENDING and for this asset), or else every PENDING request of the asset
     * (one cleaning answers them all, like the prototype).
     */
    private List<SanitizationRequest> findRequestsToComplete(String assetId, String requestId) {
        if (requestId == null) {
            return requestRepository.findByAssetIdAndStatus(assetId, SanitizationRequestStatus.PENDING);
        }
        SanitizationRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Sanitization request", requestId));
        if (!request.getAssetId().equals(assetId)) {
            throw new BusinessException("Request " + requestId + " is for asset " + request.getAssetId());
        }
        if (request.getStatus() != SanitizationRequestStatus.PENDING) {
            throw new BusinessException("Request " + requestId + " is already " + request.getStatus());
        }
        return List.of(request);
    }

    private SanitizationRecord buildRecord(AssetSummary asset, SanitizeAssetRequest body,
                                           List<SanitizationRequest> requestsToComplete) {
        SanitizationRecord record = new SanitizationRecord();
        record.setSanitizationId(String.format(MaintenanceConstants.SANITIZATION_RECORD_ID_FORMAT,
                recordRepository.getNextRecordNumber()));
        record.setCertificateNo(String.format(MaintenanceConstants.SANITIZATION_CERTIFICATE_FORMAT,
                recordRepository.getNextCertificateNumber()));
        record.setAssetId(asset.getAssetId());
        record.setHospitalId(asset.getCurrentHospitalId());
        record.setEquipmentName(asset.getEquipmentName());
        record.setSerialNumber(asset.getSerialNumber());
        if (!requestsToComplete.isEmpty()) {
            record.setRequestId(requestsToComplete.get(0).getRequestId());
        }
        String protocol = emptyToNull(body.getProtocol());
        record.setProtocol(protocol == null ? defaultProtocol : protocol);
        record.setAssetCondition(body.getCondition());
        record.setNotes(emptyToNull(body.getNotes()));
        record.setPerformedBy(CurrentUserHelper.getCurrentUser().getUserId());
        record.setPerformedAt(LocalDateTime.now(clock));
        return record;
    }

    private void completeRequests(List<SanitizationRequest> requests, SanitizationRecord record) {
        for (SanitizationRequest request : requests) {
            request.setStatus(SanitizationRequestStatus.COMPLETED);
            request.setCertificateNo(record.getCertificateNo());
            request.setCompletedAt(record.getPerformedAt());
            requestRepository.save(request);
        }
    }

    /** Audit + Inventory Manager (central, no target hospital) + the asset's Hospital Manager (with hospital). */
    private void reportSanitization(SanitizationRecord record, String newStatus) {
        String assetId = record.getAssetId();
        String title = "Sanitization cleared: " + assetId;
        String message = assetId + " certified clean (" + record.getCertificateNo() + "), now " + newStatus + ".";
        auditLogSender.sendAudit(AuditAction.ASSET_SANITIZED, MaintenanceConstants.AUDIT_ENTITY_SANITIZATION_RECORD,
                record.getSanitizationId(), "Certified clean " + assetId + " (" + record.getCertificateNo() + ")");
        notificationSender.sendToRoles(List.of(RoleConstants.INVENTORY_MANAGER), AlertSeverity.INFO, title, message,
                MaintenanceConstants.LINK_INVENTORY_READINESS, assetId);
        if (record.getHospitalId() != null) {
            notificationSender.sendToHospitalManager(record.getHospitalId(), AlertSeverity.INFO, title, message,
                    MaintenanceConstants.LINK_HOSPITAL_INVENTORY, assetId);
        }
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
