package com.equipcare.rental.entity;

import com.equipcare.rental.enums.RentalRequestStatus;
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
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Table rental.rental_request: a renter's request for one catalog item.
 * Daily rate, deposit and renter name are SNAPSHOTS taken at submit time, so later changes to the
 * catalog item or the renter's profile never change an existing request.
 */
@Entity
@Table(name = "rental_request")
@Getter
@Setter
@NoArgsConstructor
public class RentalRequest {

    @Id
    @Column(name = "request_id")
    private String requestId;

    @Column(name = "contract_no", nullable = false, unique = true)
    private String contractNo;

    @Column(name = "renter_id", nullable = false)
    private String renterId;

    @Column(name = "renter_name")
    private String renterName;

    @Column(name = "catalog_item_id", nullable = false)
    private String catalogItemId;

    @Column(name = "asset_id", nullable = false)
    private String assetId;

    @Column(name = "hospital_id")
    private String hospitalId;

    @Column(name = "facility_name")
    private String facilityName;

    @Column(name = "delivery_address")
    private String deliveryAddress;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "duration_days", nullable = false)
    private int durationDays;

    @Column(name = "daily_rate", nullable = false)
    private BigDecimal dailyRate;

    @Column(name = "rental_cost", nullable = false)
    private BigDecimal rentalCost;

    @Column(name = "security_deposit", nullable = false)
    private BigDecimal securityDeposit;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private RentalRequestStatus status;

    @Column(name = "notes")
    private String notes;

    /** Reason of a rejection or cancellation, or the Hospital Manager's approval note. */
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
}
