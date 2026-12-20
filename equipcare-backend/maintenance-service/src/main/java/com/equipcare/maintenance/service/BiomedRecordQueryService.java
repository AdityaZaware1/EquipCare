package com.equipcare.maintenance.service;

import com.equipcare.maintenance.dto.CalibrationRecordResponse;
import com.equipcare.maintenance.dto.InspectionRecordResponse;
import com.equipcare.maintenance.dto.MaintenanceRecordResponse;
import com.equipcare.maintenance.entity.CalibrationRecord;
import com.equipcare.maintenance.entity.InspectionRecord;
import com.equipcare.maintenance.entity.MaintenanceRecord;
import com.equipcare.maintenance.mapper.RecordMapper;
import com.equipcare.maintenance.repository.CalibrationRecordRepository;
import com.equipcare.maintenance.repository.InspectionRecordRepository;
import com.equipcare.maintenance.repository.MaintenanceRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Reading maintenance, calibration and inspection records, newest first.
 * ?assetId= is optional. A Hospital Manager only sees records of their own hospital.
 */
@Service
public class BiomedRecordQueryService {

    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final CalibrationRecordRepository calibrationRecordRepository;
    private final InspectionRecordRepository inspectionRecordRepository;
    private final HospitalAccessGuard hospitalAccessGuard;

    public BiomedRecordQueryService(MaintenanceRecordRepository maintenanceRecordRepository,
                                    CalibrationRecordRepository calibrationRecordRepository,
                                    InspectionRecordRepository inspectionRecordRepository,
                                    HospitalAccessGuard hospitalAccessGuard) {
        this.maintenanceRecordRepository = maintenanceRecordRepository;
        this.calibrationRecordRepository = calibrationRecordRepository;
        this.inspectionRecordRepository = inspectionRecordRepository;
        this.hospitalAccessGuard = hospitalAccessGuard;
    }

    @Transactional(readOnly = true)
    public List<MaintenanceRecordResponse> listMaintenanceRecords(String assetId) {
        List<MaintenanceRecord> records;
        if (isBlank(assetId)) {
            records = maintenanceRecordRepository.findAllByOrderByPerformedAtDescMaintenanceIdDesc();
        } else {
            records = maintenanceRecordRepository.findByAssetIdOrderByPerformedAtDescMaintenanceIdDesc(assetId.trim());
        }
        List<MaintenanceRecordResponse> responses = new ArrayList<>();
        for (MaintenanceRecord record : records) {
            if (hospitalAccessGuard.canSeeHospital(record.getHospitalId())) {
                responses.add(RecordMapper.toResponse(record));
            }
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public List<CalibrationRecordResponse> listCalibrationRecords(String assetId) {
        List<CalibrationRecord> records;
        if (isBlank(assetId)) {
            records = calibrationRecordRepository.findAllByOrderByPerformedAtDescCalibrationIdDesc();
        } else {
            records = calibrationRecordRepository.findByAssetIdOrderByPerformedAtDescCalibrationIdDesc(assetId.trim());
        }
        List<CalibrationRecordResponse> responses = new ArrayList<>();
        for (CalibrationRecord record : records) {
            if (hospitalAccessGuard.canSeeHospital(record.getHospitalId())) {
                responses.add(RecordMapper.toResponse(record));
            }
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public List<InspectionRecordResponse> listInspectionRecords(String assetId) {
        List<InspectionRecord> records;
        if (isBlank(assetId)) {
            records = inspectionRecordRepository.findAllByOrderByPerformedAtDescInspectionIdDesc();
        } else {
            records = inspectionRecordRepository.findByAssetIdOrderByPerformedAtDescInspectionIdDesc(assetId.trim());
        }
        List<InspectionRecordResponse> responses = new ArrayList<>();
        for (InspectionRecord record : records) {
            if (hospitalAccessGuard.canSeeHospital(record.getHospitalId())) {
                responses.add(RecordMapper.toResponse(record));
            }
        }
        return responses;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
