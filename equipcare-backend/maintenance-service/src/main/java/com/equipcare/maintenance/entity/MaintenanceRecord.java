package com.equipcare.maintenance.entity;

import com.equipcare.maintenance.enums.MaintenanceOutcome;
import com.equipcare.maintenance.enums.MaintenanceType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Table maintenance.maintenance_record: one maintenance job (service or repair) on an asset.
 */
@Entity
@Table(name = "maintenance_record")
@Getter
@Setter
@NoArgsConstructor
public class MaintenanceRecord {

    @Id
    @Column(name = "maintenance_id")
    private String maintenanceId;

    @Column(name = "asset_id")
    private String assetId;

    /** Where the asset was at the time. Null = central warehouse. */
    @Column(name = "hospital_id")
    private String hospitalId;

    /** Snapshot copied from inventory-service when the row is saved. */
    @Column(name = "equipment_name")
    private String equipmentName;

    @Column(name = "serial_number")
    private String serialNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "maintenance_type")
    private MaintenanceType maintenanceType;

    @Enumerated(EnumType.STRING)
    @Column(name = "outcome_status")
    private MaintenanceOutcome outcomeStatus;

    @Column(name = "cost")
    private BigDecimal cost;

    @Column(name = "notes")
    private String notes;

    @Column(name = "technician_id")
    private String technicianId;

    /** Set when this job belongs to a maintenance ticket. */
    @Column(name = "ticket_id")
    private String ticketId;

    @Column(name = "performed_at")
    private LocalDateTime performedAt;
}
