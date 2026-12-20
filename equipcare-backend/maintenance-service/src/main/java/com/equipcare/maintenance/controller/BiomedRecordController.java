package com.equipcare.maintenance.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.maintenance.dto.CalibrationRecordRequest;
import com.equipcare.maintenance.dto.CalibrationRecordResponse;
import com.equipcare.maintenance.dto.InspectionRecordRequest;
import com.equipcare.maintenance.dto.InspectionRecordResponse;
import com.equipcare.maintenance.dto.MaintenanceRecordRequest;
import com.equipcare.maintenance.dto.MaintenanceRecordResponse;
import com.equipcare.maintenance.service.BiomedOutcomeService;
import com.equipcare.maintenance.service.BiomedRecordQueryService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Recording (Maintenance team) and reading maintenance, calibration and inspection records. */
@RestController
@RequestMapping("/api/maintenance")
public class BiomedRecordController {

    private final BiomedOutcomeService outcomeService;
    private final BiomedRecordQueryService recordQueryService;

    public BiomedRecordController(BiomedOutcomeService outcomeService, BiomedRecordQueryService recordQueryService) {
        this.outcomeService = outcomeService;
        this.recordQueryService = recordQueryService;
    }

    @PostMapping("/assets/{assetId}/maintenance")
    @PreAuthorize(RoleConstants.IS_MAINTENANCE)
    public MaintenanceRecordResponse recordMaintenance(@PathVariable String assetId,
                                                       @Valid @RequestBody MaintenanceRecordRequest request) {
        return outcomeService.recordMaintenance(assetId, request);
    }

    @PostMapping("/assets/{assetId}/calibration")
    @PreAuthorize(RoleConstants.IS_MAINTENANCE)
    public CalibrationRecordResponse recordCalibration(@PathVariable String assetId,
                                                       @Valid @RequestBody CalibrationRecordRequest request) {
        return outcomeService.recordCalibration(assetId, request);
    }

    @PostMapping("/assets/{assetId}/inspection")
    @PreAuthorize(RoleConstants.IS_MAINTENANCE)
    public InspectionRecordResponse recordInspection(@PathVariable String assetId,
                                                     @Valid @RequestBody InspectionRecordRequest request) {
        return outcomeService.recordInspection(assetId, request);
    }

    @GetMapping("/records/maintenance")
    @PreAuthorize(RoleConstants.IS_MAINTENANCE_RECORD_VIEWER)
    public List<MaintenanceRecordResponse> listMaintenanceRecords(@RequestParam(required = false) String assetId) {
        return recordQueryService.listMaintenanceRecords(assetId);
    }

    @GetMapping("/records/calibration")
    @PreAuthorize(RoleConstants.IS_MAINTENANCE_RECORD_VIEWER)
    public List<CalibrationRecordResponse> listCalibrationRecords(@RequestParam(required = false) String assetId) {
        return recordQueryService.listCalibrationRecords(assetId);
    }

    @GetMapping("/records/inspection")
    @PreAuthorize(RoleConstants.IS_MAINTENANCE_RECORD_VIEWER)
    public List<InspectionRecordResponse> listInspectionRecords(@RequestParam(required = false) String assetId) {
        return recordQueryService.listInspectionRecords(assetId);
    }
}
