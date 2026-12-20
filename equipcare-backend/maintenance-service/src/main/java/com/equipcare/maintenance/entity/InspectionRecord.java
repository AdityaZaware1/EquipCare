package com.equipcare.maintenance.entity;

import com.equipcare.maintenance.enums.InspectionResult;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Table maintenance.inspection_record: one safety inspection of an asset.
 */
@Entity
@Table(name = "inspection_record")
@Getter
@Setter
@NoArgsConstructor
public class InspectionRecord {

    @Id
    @Column(name = "inspection_id")
    private String inspectionId;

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
    @Column(name = "result")
    private InspectionResult result;

    /** 0 - 100. */
    @Column(name = "checklist_score")
    private Integer checklistScore;

    @Column(name = "notes")
    private String notes;

    @Column(name = "inspector_id")
    private String inspectorId;

    @Column(name = "performed_at")
    private LocalDateTime performedAt;
}
