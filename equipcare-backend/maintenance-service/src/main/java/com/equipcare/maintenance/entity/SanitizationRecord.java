package com.equipcare.maintenance.entity;

import com.equipcare.maintenance.enums.EquipmentCondition;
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
 * Table maintenance.sanitization_record: a sanitization certificate (one cleaning of one asset).
 */
@Entity
@Table(name = "sanitization_record")
@Getter
@Setter
@NoArgsConstructor
public class SanitizationRecord {

    @Id
    @Column(name = "sanitization_id")
    private String sanitizationId;

    /** SAN-000001, from a database sequence. */
    @Column(name = "certificate_no")
    private String certificateNo;

    @Column(name = "asset_id")
    private String assetId;

    @Column(name = "hospital_id")
    private String hospitalId;

    /** Snapshot copied from inventory-service when the row is saved. */
    @Column(name = "equipment_name")
    private String equipmentName;

    @Column(name = "serial_number")
    private String serialNumber;

    @Column(name = "request_id")
    private String requestId;

    @Column(name = "protocol")
    private String protocol;

    @Enumerated(EnumType.STRING)
    @Column(name = "asset_condition")
    private EquipmentCondition assetCondition;

    @Column(name = "notes")
    private String notes;

    @Column(name = "performed_by")
    private String performedBy;

    @Column(name = "performed_at")
    private LocalDateTime performedAt;
}
