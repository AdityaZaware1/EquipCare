package com.equipcare.rental.entity;

import com.equipcare.rental.enums.ReturnCondition;
import com.equipcare.rental.enums.ReturnStatus;
import com.equipcare.rental.enums.ReturnType;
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

/** Table rental.return_request: the way back of one rental (renter return, hospital recall, or due date). */
@Entity
@Table(name = "return_request")
@Getter
@Setter
@NoArgsConstructor
public class ReturnRequest {

    @Id
    @Column(name = "return_id")
    private String returnId;

    @Column(name = "rental_id", nullable = false)
    private String rentalId;

    @Column(name = "renter_id", nullable = false)
    private String renterId;

    @Column(name = "hospital_id")
    private String hospitalId;

    @Column(name = "asset_id", nullable = false)
    private String assetId;

    @Enumerated(EnumType.STRING)
    @Column(name = "return_type", nullable = false)
    private ReturnType returnType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ReturnStatus status;

    @Column(name = "preferred_date")
    private LocalDate preferredDate;

    @Column(name = "pickup_address")
    private String pickupAddress;

    @Column(name = "reason")
    private String reason;

    /** The logistics RETURN_PICKUP job. */
    @Column(name = "pickup_job_id")
    private String pickupJobId;

    @Enumerated(EnumType.STRING)
    @Column(name = "receipt_condition")
    private ReturnCondition receiptCondition;

    @Column(name = "receipt_notes")
    private String receiptNotes;

    @Column(name = "received_by")
    private String receivedBy;

    @Column(name = "received_at")
    private LocalDateTime receivedAt;

    /** The maintenance ticket opened on receipt (in maintenance-service). */
    @Column(name = "post_return_ticket_id")
    private String postReturnTicketId;

    /** The sanitization request opened on receipt (in maintenance-service). */
    @Column(name = "post_return_sanitization_id")
    private String postReturnSanitizationId;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "created_by", nullable = false)
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
