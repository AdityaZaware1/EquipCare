package com.equipcare.maintenance.mapper;

import com.equipcare.maintenance.dto.SanitizationRecordResponse;
import com.equipcare.maintenance.dto.SanitizationRequestResponse;
import com.equipcare.maintenance.entity.SanitizationRecord;
import com.equipcare.maintenance.entity.SanitizationRequest;

/** Converts sanitization requests and certificates into the JSON objects sent to React. */
public final class SanitizationMapper {

    private SanitizationMapper() {
    }

    public static SanitizationRequestResponse toResponse(SanitizationRequest request) {
        return SanitizationRequestResponse.builder()
                .requestId(request.getRequestId())
                .assetId(request.getAssetId())
                .hospitalId(request.getHospitalId())
                .equipmentName(request.getEquipmentName())
                .serialNumber(request.getSerialNumber())
                .source(request.getSource())
                .rentalId(request.getRentalId())
                .raisedByUserId(request.getRaisedByUserId())
                .preferredDate(request.getPreferredDate())
                .reason(request.getReason())
                .notes(request.getNotes())
                .status(request.getStatus())
                .certificateNo(request.getCertificateNo())
                .createdAt(request.getCreatedAt())
                .completedAt(request.getCompletedAt())
                .build();
    }

    public static SanitizationRecordResponse toResponse(SanitizationRecord record) {
        return SanitizationRecordResponse.builder()
                .sanitizationId(record.getSanitizationId())
                .certificateNo(record.getCertificateNo())
                .assetId(record.getAssetId())
                .hospitalId(record.getHospitalId())
                .equipmentName(record.getEquipmentName())
                .serialNumber(record.getSerialNumber())
                .requestId(record.getRequestId())
                .protocol(record.getProtocol())
                .assetCondition(record.getAssetCondition())
                .notes(record.getNotes())
                .performedBy(record.getPerformedBy())
                .performedAt(record.getPerformedAt())
                .build();
    }
}
