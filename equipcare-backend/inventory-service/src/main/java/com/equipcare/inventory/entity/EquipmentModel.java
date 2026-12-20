package com.equipcare.inventory.entity;

import com.equipcare.inventory.enums.RecordStatus;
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

import java.time.LocalDateTime;

/**
 * Table inventory.equipment_model: one make + model number, for example "Philips IntelliVue MX800".
 */
@Entity
@Table(name = "equipment_model")
@Getter
@Setter
@NoArgsConstructor
public class EquipmentModel {

    @Id
    @Column(name = "model_id")
    private String modelId;

    /** Every model belongs to one category. (@ManyToOne loads the category together with the model.) */
    @ManyToOne
    @JoinColumn(name = "category_id", nullable = false)
    private EquipmentCategory category;

    @Column(name = "equipment_name", nullable = false)
    private String equipmentName;

    @Column(name = "manufacturer", nullable = false)
    private String manufacturer;

    @Column(name = "model_number", nullable = false)
    private String modelNumber;

    @Column(name = "description")
    private String description;

    @Column(name = "specifications")
    private String specifications;

    @Column(name = "default_lifespan_years")
    private Integer defaultLifespanYears;

    @Column(name = "default_maintenance_interval_days")
    private Integer defaultMaintenanceIntervalDays;

    @Column(name = "default_calibration_interval_days")
    private Integer defaultCalibrationIntervalDays;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private RecordStatus status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
