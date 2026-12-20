package com.equipcare.inventory.entity;

import com.equipcare.inventory.enums.AssetCondition;
import com.equipcare.inventory.enums.CalibrationStatus;
import com.equipcare.inventory.enums.CustodyStatus;
import com.equipcare.inventory.enums.InspectionStatus;
import com.equipcare.inventory.enums.MaintenanceStatus;
import com.equipcare.inventory.enums.OperationalStatus;
import com.equipcare.inventory.enums.OwnershipType;
import com.equipcare.inventory.enums.PoolType;
import com.equipcare.inventory.enums.SanitizationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Table inventory.equipment_asset: ONE physical device with its own serial number.
 *
 * "shareable", "rentable" and "emergencyReserve" are NOT stored here:
 * they are worked out from poolType when we build the AssetResponse.
 */
@Entity
@Table(name = "equipment_asset")
@Getter
@Setter
@NoArgsConstructor
public class EquipmentAsset {

    @Id
    @Column(name = "asset_id")
    private String assetId;

    @ManyToOne
    @JoinColumn(name = "model_id", nullable = false)
    private EquipmentModel model;

    @Column(name = "serial_number", nullable = false)
    private String serialNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "ownership_type", nullable = false)
    private OwnershipType ownershipType;

    /** Where the device is now. Null = central warehouse. */
    @Column(name = "current_hospital_id")
    private String currentHospitalId;

    @Column(name = "location_label")
    private String locationLabel;

    @Enumerated(EnumType.STRING)
    @Column(name = "pool_type", nullable = false)
    private PoolType poolType;

    /** Only for FIXED_RESERVE assets: the hospital the reserve belongs to. */
    @Column(name = "designated_reserve_hospital_id")
    private String designatedReserveHospitalId;

    @Enumerated(EnumType.STRING)
    @Column(name = "operational_status", nullable = false)
    private OperationalStatus operationalStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "maintenance_status", nullable = false)
    private MaintenanceStatus maintenanceStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "calibration_status", nullable = false)
    private CalibrationStatus calibrationStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "inspection_status", nullable = false)
    private InspectionStatus inspectionStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "sanitization_status", nullable = false)
    private SanitizationStatus sanitizationStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "asset_condition", nullable = false)
    private AssetCondition assetCondition;

    @Enumerated(EnumType.STRING)
    @Column(name = "custody_status", nullable = false)
    private CustodyStatus custodyStatus;

    @Column(name = "maintenance_required", nullable = false)
    private boolean maintenanceRequired;

    @Column(name = "calibration_required", nullable = false)
    private boolean calibrationRequired;

    @Column(name = "inspection_required", nullable = false)
    private boolean inspectionRequired;

    @Column(name = "maintenance_interval_days")
    private Integer maintenanceIntervalDays;

    @Column(name = "calibration_interval_days")
    private Integer calibrationIntervalDays;

    @Column(name = "purchase_date")
    private LocalDate purchaseDate;

    @Column(name = "purchase_cost")
    private BigDecimal purchaseCost;

    @Column(name = "supplier_name")
    private String supplierName;

    @Column(name = "warranty_expiry_date")
    private LocalDate warrantyExpiryDate;

    @Column(name = "invoice_reference")
    private String invoiceReference;

    @Column(name = "last_maintenance_date")
    private LocalDate lastMaintenanceDate;

    @Column(name = "next_maintenance_date")
    private LocalDate nextMaintenanceDate;

    @Column(name = "last_calibration_date")
    private LocalDate lastCalibrationDate;

    @Column(name = "next_calibration_date")
    private LocalDate nextCalibrationDate;

    @Column(name = "last_inspection_date")
    private LocalDate lastInspectionDate;

    @Column(name = "last_sanitized_date")
    private LocalDate lastSanitizedDate;

    /** Filled from Phase 3 (internal sharing) when the asset is allocated to a request. */
    @Column(name = "current_allocation_id")
    private String currentAllocationId;

    @Column(name = "created_by")
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
