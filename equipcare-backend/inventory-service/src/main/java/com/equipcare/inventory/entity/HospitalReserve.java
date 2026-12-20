package com.equipcare.inventory.entity;

import com.equipcare.inventory.enums.Criticality;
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

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Table inventory.hospital_reserve: the minimum stock a hospital must always keep
 * of one category (or of one model, when model is set).
 */
@Entity
@Table(name = "hospital_reserve")
@Getter
@Setter
@NoArgsConstructor
public class HospitalReserve {

    @Id
    @Column(name = "reserve_id")
    private String reserveId;

    @Column(name = "hospital_id", nullable = false)
    private String hospitalId;

    @ManyToOne
    @JoinColumn(name = "category_id", nullable = false)
    private EquipmentCategory category;

    /** Null = the rule is for the whole category. */
    @ManyToOne
    @JoinColumn(name = "model_id")
    private EquipmentModel model;

    @Column(name = "minimum_quantity", nullable = false)
    private int minimumQuantity;

    /** 0 - 100. "Keep at least this percent of the hospital's units of this kind." */
    @Column(name = "reserve_percentage", nullable = false)
    private int reservePercentage;

    @Enumerated(EnumType.STRING)
    @Column(name = "criticality", nullable = false)
    private Criticality criticality;

    @Column(name = "effective_date", nullable = false)
    private LocalDate effectiveDate;

    @Column(name = "approved_by")
    private String approvedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private RecordStatus status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
