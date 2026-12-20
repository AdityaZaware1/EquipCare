package com.equipcare.maintenance.entity;

import com.equipcare.maintenance.enums.CalibrationResult;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Table maintenance.calibration_record: one calibration of an asset.
 */
@Entity
@Table(name = "calibration_record")
@Getter
@Setter
@NoArgsConstructor
public class CalibrationRecord {

    @Id
    @Column(name = "calibration_id")
    private String calibrationId;

    @Column(name = "asset_id")
    private String assetId;

    @Column(name = "hospital_id")
    private String hospitalId;

    /** Snapshot copied from inventory-service when the row is saved. */
    @Column(name = "equipment_name")
    private String equipmentName;

    @Column(name = "serial_number")
    private String serialNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "result_status")
    private CalibrationResult resultStatus;

    /** Required (and unique) for VALID / DUE_SOON. */
    @Column(name = "certificate_no")
    private String certificateNo;

    @Column(name = "next_due_date")
    private LocalDate nextDueDate;

    @Column(name = "notes")
    private String notes;

    @Column(name = "technician_id")
    private String technicianId;

    @Column(name = "performed_at")
    private LocalDateTime performedAt;
}
