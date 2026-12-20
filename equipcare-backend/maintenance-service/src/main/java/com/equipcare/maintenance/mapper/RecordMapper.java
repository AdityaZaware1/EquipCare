package com.equipcare.maintenance.mapper;

import com.equipcare.maintenance.dto.CalibrationRecordResponse;
import com.equipcare.maintenance.dto.InspectionRecordResponse;
import com.equipcare.maintenance.dto.MaintenanceRecordResponse;
import com.equipcare.maintenance.entity.CalibrationRecord;
import com.equipcare.maintenance.entity.InspectionRecord;
import com.equipcare.maintenance.entity.MaintenanceRecord;

/** Converts maintenance, calibration and inspection records into the JSON objects sent to React. */
public final class RecordMapper {

    private RecordMapper() {
    }

    public static MaintenanceRecordResponse toResponse(MaintenanceRecord record) {
        return MaintenanceRecordResponse.builder()
                .maintenanceId(record.getMaintenanceId())
                .assetId(record.getAssetId())
                .hospitalId(record.getHospitalId())
                .equipmentName(record.getEquipmentName())
                .serialNumber(record.getSerialNumber())
                .maintenanceType(record.getMaintenanceType())
                .outcomeStatus(record.getOutcomeStatus())
                .cost(record.getCost())
                .notes(record.getNotes())
                .technicianId(record.getTechnicianId())
                .ticketId(record.getTicketId())
                .performedAt(record.getPerformedAt())
                .build();
    }

    public static CalibrationRecordResponse toResponse(CalibrationRecord record) {
        return CalibrationRecordResponse.builder()
                .calibrationId(record.getCalibrationId())
                .assetId(record.getAssetId())
                .hospitalId(record.getHospitalId())
                .equipmentName(record.getEquipmentName())
                .serialNumber(record.getSerialNumber())
                .resultStatus(record.getResultStatus())
                .certificateNo(record.getCertificateNo())
                .nextDueDate(record.getNextDueDate())
                .notes(record.getNotes())
                .technicianId(record.getTechnicianId())
                .performedAt(record.getPerformedAt())
                .build();
    }

    public static InspectionRecordResponse toResponse(InspectionRecord record) {
        return InspectionRecordResponse.builder()
                .inspectionId(record.getInspectionId())
                .assetId(record.getAssetId())
                .hospitalId(record.getHospitalId())
                .equipmentName(record.getEquipmentName())
                .serialNumber(record.getSerialNumber())
                .result(record.getResult())
                .checklistScore(record.getChecklistScore())
                .notes(record.getNotes())
                .inspectorId(record.getInspectorId())
                .performedAt(record.getPerformedAt())
                .build();
    }
}
