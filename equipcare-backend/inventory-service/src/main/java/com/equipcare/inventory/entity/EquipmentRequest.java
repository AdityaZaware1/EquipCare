package com.equipcare.inventory.entity;

import com.equipcare.inventory.enums.RequestPriority;
import com.equipcare.inventory.enums.RequestStatus;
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
 * Table inventory.equipment_request: a hospital asks for N units of ONE equipment model.
 * (The prototype allowed a list of items per request; we keep one item per request to stay simple.)
 */
@Entity
@Table(name = "equipment_request")
@Getter
@Setter
@NoArgsConstructor
public class EquipmentRequest {

    @Id
    @Column(name = "request_id")
    private String requestId;

    @Column(name = "hospital_id", nullable = false)
    private String hospitalId;

    @Column(name = "requested_by", nullable = false)
    private String requestedBy;

    @ManyToOne
    @JoinColumn(name = "model_id", nullable = false)
    private EquipmentModel model;

    @ManyToOne
    @JoinColumn(name = "category_id", nullable = false)
    private EquipmentCategory category;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    /** How many units are already allocated. */
    @Column(name = "fulfilled_quantity", nullable = false)
    private int fulfilledQuantity;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false)
    private RequestPriority priority;

    @Column(name = "purpose", nullable = false)
    private String purpose;

    @Column(name = "required_by", nullable = false)
    private LocalDate requiredBy;

    @Column(name = "special_specifications")
    private String specialSpecifications;

    @Column(name = "notes")
    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private RequestStatus status;

    @Column(name = "decision_notes")
    private String decisionNotes;

    @Column(name = "decided_by")
    private String decidedBy;

    @Column(name = "decided_at")
    private LocalDateTime decidedAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /** Units still needed = quantity - fulfilledQuantity (never below 0). */
    public int getRemainingQuantity() {
        return Math.max(0, quantity - fulfilledQuantity);
    }
}
