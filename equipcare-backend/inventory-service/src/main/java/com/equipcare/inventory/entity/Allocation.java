package com.equipcare.inventory.entity;

import com.equipcare.inventory.enums.AllocationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Table inventory.allocation: "these assets from ONE source go to the requesting hospital".
 * The asset list is stored in the link table inventory.allocation_item.
 */
@Entity
@Table(name = "allocation")
@Getter
@Setter
@NoArgsConstructor
public class Allocation {

    @Id
    @Column(name = "allocation_id")
    private String allocationId;

    @Column(name = "request_id", nullable = false)
    private String requestId;

    /** Null = central warehouse. */
    @Column(name = "source_hospital_id")
    private String sourceHospitalId;

    @Column(name = "destination_hospital_id", nullable = false)
    private String destinationHospitalId;

    @ManyToOne
    @JoinColumn(name = "model_id", nullable = false)
    private EquipmentModel model;

    @Column(name = "allocated_by", nullable = false)
    private String allocatedBy;

    @Column(name = "allocation_date", nullable = false)
    private LocalDate allocationDate;

    @Column(name = "expected_delivery_date")
    private LocalDate expectedDeliveryDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private AllocationStatus status;

    @Column(name = "notes")
    private String notes;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * The assets of this allocation. @ManyToMany + @JoinTable means:
     * "read and write the rows of allocation_item (allocation_id, asset_id) for me".
     */
    @ManyToMany
    @JoinTable(name = "allocation_item",
            joinColumns = @JoinColumn(name = "allocation_id"),
            inverseJoinColumns = @JoinColumn(name = "asset_id"))
    @OrderBy("assetId ASC")
    private List<EquipmentAsset> assets = new ArrayList<>();
}
