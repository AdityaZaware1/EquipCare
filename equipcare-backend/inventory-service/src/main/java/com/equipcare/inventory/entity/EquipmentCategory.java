package com.equipcare.inventory.entity;

import com.equipcare.inventory.enums.RecordStatus;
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
 * Table inventory.equipment_category, for example "Critical Care Equipment" (code VNT).
 * The category code is used inside every asset id: EQ-VNT-000001.
 */
@Entity
@Table(name = "equipment_category")
@Getter
@Setter
@NoArgsConstructor
public class EquipmentCategory {

    @Id
    @Column(name = "category_id")
    private String categoryId;

    @Column(name = "category_name", nullable = false, unique = true)
    private String categoryName;

    /** 2 to 5 letters, always uppercase. */
    @Column(name = "category_code", nullable = false, unique = true)
    private String categoryCode;

    @Column(name = "description")
    private String description;

    @Column(name = "calibration_applicable", nullable = false)
    private boolean calibrationApplicable;

    @Column(name = "maintenance_applicable", nullable = false)
    private boolean maintenanceApplicable;

    @Column(name = "default_maintenance_interval_days", nullable = false)
    private int defaultMaintenanceIntervalDays;

    /** 0 when calibration does not apply (for example stretchers). */
    @Column(name = "default_calibration_interval_days", nullable = false)
    private int defaultCalibrationIntervalDays;

    /** Suggested pool split in percent. The 3 values always total 100. */
    @Column(name = "pool_split_fixed_pct", nullable = false)
    private int poolSplitFixedPct;

    @Column(name = "pool_split_sharing_pct", nullable = false)
    private int poolSplitSharingPct;

    @Column(name = "pool_split_rental_pct", nullable = false)
    private int poolSplitRentalPct;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private RecordStatus status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
