package com.equipcare.maintenance.entity;

import com.equipcare.maintenance.enums.SanitizationRequestStatus;
import com.equipcare.maintenance.enums.SanitizationSource;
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
 * Table maintenance.sanitization_request: a "please clean this" request. PENDING until a certificate completes it.
 */
@Entity
@Table(name = "sanitization_request")
@Getter
@Setter
@NoArgsConstructor
public class SanitizationRequest {

    @Id
    @Column(name = "request_id")
    private String requestId;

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
    @Column(name = "source")
    private SanitizationSource source;

    /** Phase 6 (rentals). */
    @Column(name = "rental_id")
    private String rentalId;

    @Column(name = "raised_by_user_id")
    private String raisedByUserId;

    @Column(name = "preferred_date")
    private LocalDate preferredDate;

    @Column(name = "reason")
    private String reason;

    @Column(name = "notes")
    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private SanitizationRequestStatus status;

    /** The SAN- certificate that completed it. */
    @Column(name = "certificate_no")
    private String certificateNo;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;
}
