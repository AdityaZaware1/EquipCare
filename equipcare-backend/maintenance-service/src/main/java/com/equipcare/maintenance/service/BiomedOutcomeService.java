package com.equipcare.maintenance.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.maintenance.constants.MaintenanceConstants;
import com.equipcare.maintenance.dto.AssetSummary;
import com.equipcare.maintenance.dto.CalibrationRecordRequest;
import com.equipcare.maintenance.dto.CalibrationRecordResponse;
import com.equipcare.maintenance.dto.ExpenseRequest;
import com.equipcare.maintenance.dto.InspectionRecordRequest;
import com.equipcare.maintenance.dto.InspectionRecordResponse;
import com.equipcare.maintenance.dto.MaintenanceRecordRequest;
import com.equipcare.maintenance.dto.MaintenanceRecordResponse;
import com.equipcare.maintenance.dto.ReadinessUpdateRequest;
import com.equipcare.maintenance.entity.CalibrationRecord;
import com.equipcare.maintenance.entity.InspectionRecord;
import com.equipcare.maintenance.entity.MaintenanceRecord;
import com.equipcare.maintenance.enums.AlertSeverity;
import com.equipcare.maintenance.enums.AuditAction;
import com.equipcare.maintenance.enums.CalibrationResult;
import com.equipcare.maintenance.enums.MaintenanceOutcome;
import com.equipcare.maintenance.enums.ReadinessCheckType;
import com.equipcare.maintenance.mapper.RecordMapper;
import com.equipcare.maintenance.repository.CalibrationRecordRepository;
import com.equipcare.maintenance.repository.InspectionRecordRepository;
import com.equipcare.maintenance.repository.MaintenanceRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * The maintenance team records a maintenance job, a calibration or an inspection (port of
 * Engine.recordMaintenanceOutcome in shared/core.js).
 *
 * Order inside ONE transaction: save the record -> ask inventory-service to update the asset ->
 * audit + notification. If inventory-service fails, InventoryGateway throws and the record is rolled back.
 */
@Service
public class BiomedOutcomeService {

    /** These calibration results mean "a valid certificate exists", so a certificate number is required. */
    private static final List<CalibrationResult> CERTIFIED_RESULTS =
            List.of(CalibrationResult.VALID, CalibrationResult.DUE_SOON);

    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final CalibrationRecordRepository calibrationRecordRepository;
    private final InspectionRecordRepository inspectionRecordRepository;
    private final InventoryGateway inventoryGateway;
    private final MaintenanceTicketService ticketService;
    private final AuditLogSender auditLogSender;
    private final NotificationSender notificationSender;
    private final Clock clock;

    public BiomedOutcomeService(MaintenanceRecordRepository maintenanceRecordRepository,
                                CalibrationRecordRepository calibrationRecordRepository,
                                InspectionRecordRepository inspectionRecordRepository,
                                InventoryGateway inventoryGateway,
                                MaintenanceTicketService ticketService,
                                AuditLogSender auditLogSender,
                                NotificationSender notificationSender,
                                Clock clock) {
        this.maintenanceRecordRepository = maintenanceRecordRepository;
        this.calibrationRecordRepository = calibrationRecordRepository;
        this.inspectionRecordRepository = inspectionRecordRepository;
        this.inventoryGateway = inventoryGateway;
        this.ticketService = ticketService;
        this.auditLogSender = auditLogSender;
        this.notificationSender = notificationSender;
        this.clock = clock;
    }

    @Transactional
    public MaintenanceRecordResponse recordMaintenance(String assetId, MaintenanceRecordRequest request) {
        AssetSummary asset = inventoryGateway.getWorkableAsset(assetId);
        String ticketId = emptyToNull(request.getTicketId());
        if (ticketId != null) {
            ticketService.checkTicketIsOpenForAsset(ticketId, assetId);
        }

        BigDecimal cost = request.getCost() == null ? BigDecimal.ZERO : request.getCost();
        MaintenanceRecord record = new MaintenanceRecord();
        record.setMaintenanceId(String.format(MaintenanceConstants.MAINTENANCE_ID_FORMAT,
                maintenanceRecordRepository.getNextMaintenanceNumber()));
        copyAssetSnapshot(record, asset);
        record.setMaintenanceType(request.getMaintenanceType());
        record.setOutcomeStatus(request.getOutcomeStatus());
        record.setCost(cost);
        record.setNotes(emptyToNull(request.getNotes()));
        record.setTechnicianId(currentUserId());
        record.setTicketId(ticketId);
        record.setPerformedAt(LocalDateTime.now(clock));
        maintenanceRecordRepository.saveAndFlush(record);

        AssetSummary updatedAsset = sendReadiness(assetId, ReadinessUpdateRequest.builder()
                .checkType(ReadinessCheckType.MAINTENANCE)
                .maintenanceStatus(request.getOutcomeStatus().name()), record.getMaintenanceId(), record.getNotes());
        if (cost.signum() > 0) {
            recordMaintenanceExpense(record);
        }
        if (ticketId != null && request.getOutcomeStatus() == MaintenanceOutcome.CLEARED) {
            ticketService.moveToInProgress(ticketId, currentUserId());
        }

        reportOutcome(updatedAsset, ReadinessCheckType.MAINTENANCE, AuditAction.MAINTENANCE_RECORDED,
                MaintenanceConstants.AUDIT_ENTITY_MAINTENANCE, record.getMaintenanceId());
        return RecordMapper.toResponse(record);
    }

    @Transactional
    public CalibrationRecordResponse recordCalibration(String assetId, CalibrationRecordRequest request) {
        String certificateNo = checkCertificateNumber(request);
        AssetSummary asset = inventoryGateway.getWorkableAsset(assetId);

        CalibrationRecord record = new CalibrationRecord();
        record.setCalibrationId(String.format(MaintenanceConstants.CALIBRATION_ID_FORMAT,
                calibrationRecordRepository.getNextCalibrationNumber()));
        record.setAssetId(asset.getAssetId());
        record.setHospitalId(asset.getCurrentHospitalId());
        record.setEquipmentName(asset.getEquipmentName());
        record.setSerialNumber(asset.getSerialNumber());
        record.setResultStatus(request.getResultStatus());
        record.setCertificateNo(certificateNo);
        record.setNotes(emptyToNull(request.getNotes()));
        record.setTechnicianId(currentUserId());
        record.setPerformedAt(LocalDateTime.now(clock));
        calibrationRecordRepository.saveAndFlush(record);

        AssetSummary updatedAsset = sendReadiness(assetId, ReadinessUpdateRequest.builder()
                .checkType(ReadinessCheckType.CALIBRATION)
                .calibrationStatus(request.getResultStatus().name()), record.getCalibrationId(), record.getNotes());
        // inventory-service works out the next due date from the asset's interval; we keep a copy.
        record.setNextDueDate(updatedAsset.getNextCalibrationDate());

        reportOutcome(updatedAsset, ReadinessCheckType.CALIBRATION, AuditAction.CALIBRATION_RECORDED,
                MaintenanceConstants.AUDIT_ENTITY_CALIBRATION, record.getCalibrationId());
        return RecordMapper.toResponse(record);
    }

    @Transactional
    public InspectionRecordResponse recordInspection(String assetId, InspectionRecordRequest request) {
        AssetSummary asset = inventoryGateway.getWorkableAsset(assetId);

        InspectionRecord record = new InspectionRecord();
        record.setInspectionId(String.format(MaintenanceConstants.INSPECTION_ID_FORMAT,
                inspectionRecordRepository.getNextInspectionNumber()));
        record.setAssetId(asset.getAssetId());
        record.setHospitalId(asset.getCurrentHospitalId());
        record.setEquipmentName(asset.getEquipmentName());
        record.setSerialNumber(asset.getSerialNumber());
        record.setResult(request.getResult());
        record.setChecklistScore(request.getChecklistScore());
        record.setNotes(emptyToNull(request.getNotes()));
        record.setInspectorId(currentUserId());
        record.setPerformedAt(LocalDateTime.now(clock));
        inspectionRecordRepository.saveAndFlush(record);

        AssetSummary updatedAsset = sendReadiness(assetId, ReadinessUpdateRequest.builder()
                .checkType(ReadinessCheckType.INSPECTION)
                .inspectionStatus(request.getResult().name()), record.getInspectionId(), record.getNotes());

        reportOutcome(updatedAsset, ReadinessCheckType.INSPECTION, AuditAction.INSPECTION_RECORDED,
                MaintenanceConstants.AUDIT_ENTITY_INSPECTION, record.getInspectionId());
        return RecordMapper.toResponse(record);
    }

    /** VALID / DUE_SOON need a certificate number that was never used before. Returns the cleaned number. */
    private String checkCertificateNumber(CalibrationRecordRequest request) {
        String certificateNo = emptyToNull(request.getCertificateNo());
        if (!CERTIFIED_RESULTS.contains(request.getResultStatus())) {
            return certificateNo;
        }
        if (certificateNo == null) {
            throw new BusinessException("Certificate number is required for a VALID or DUE_SOON calibration");
        }
        if (calibrationRecordRepository.existsByCertificateNoIgnoreCase(certificateNo)) {
            throw new BusinessException("Certificate number " + certificateNo + " is already used");
        }
        return certificateNo;
    }

    private void copyAssetSnapshot(MaintenanceRecord record, AssetSummary asset) {
        record.setAssetId(asset.getAssetId());
        record.setHospitalId(asset.getCurrentHospitalId());
        record.setEquipmentName(asset.getEquipmentName());
        record.setSerialNumber(asset.getSerialNumber());
    }

    private AssetSummary sendReadiness(String assetId,
                                       ReadinessUpdateRequest.ReadinessUpdateRequestBuilder requestBuilder,
                                       String referenceId,
                                       String notes) {
        ReadinessUpdateRequest request = requestBuilder.referenceId(referenceId).notes(notes).build();
        return inventoryGateway.updateReadiness(assetId, request);
    }

    private void recordMaintenanceExpense(MaintenanceRecord record) {
        inventoryGateway.recordExpense(ExpenseRequest.builder()
                .expenseType(MaintenanceConstants.EXPENSE_TYPE_MAINTENANCE)
                .costCenter(MaintenanceConstants.COST_CENTER_CENTRAL_BIOMED)
                .assetId(record.getAssetId())
                .amount(record.getCost())
                .description("Biomedical service on " + record.getAssetId() + " (" + record.getMaintenanceType() + ")")
                .referenceId(record.getMaintenanceId())
                .build());
    }

    /** Audit log + bell notification to the Inventory Manager (a central role, so no target hospital). */
    private void reportOutcome(AssetSummary updatedAsset, ReadinessCheckType checkType, AuditAction auditAction,
                               String auditEntity, String recordId) {
        String assetId = updatedAsset.getAssetId();
        String newStatus = updatedAsset.getOperationalStatus();
        auditLogSender.sendAudit(auditAction, auditEntity, recordId,
                "Recorded " + checkType + " " + recordId + " for " + assetId + " (asset now " + newStatus + ")");
        AlertSeverity severity = AlertSeverity.WARNING;
        if (MaintenanceConstants.ASSET_STATUS_AVAILABLE.equals(newStatus)) {
            severity = AlertSeverity.INFO;
        }
        notificationSender.sendToRoles(List.of(RoleConstants.INVENTORY_MANAGER), severity,
                "Readiness update: " + assetId,
                "Biomedical team recorded " + checkType + " on " + assetId + " (now " + newStatus + ").",
                MaintenanceConstants.LINK_INVENTORY_READINESS, assetId);
    }

    private String currentUserId() {
        return CurrentUserHelper.getCurrentUser().getUserId();
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
