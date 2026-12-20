package com.equipcare.rental.entity;

import com.equipcare.rental.enums.RentalStatus;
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

/** Table rental.rental: an approved request, from AWAITING_DISPATCH until RETURNED (see RentalStatus). */
@Entity
@Table(name = "rental")
@Getter
@Setter
@NoArgsConstructor
public class Rental {

    @Id
    @Column(name = "rental_id")
    private String rentalId;

    @Column(name = "request_id", nullable = false, unique = true)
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

    @Column(name = "total_cost", nullable = false)
    private BigDecimal totalCost;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private RentalStatus status;

    /** The logistics job that delivers this rental (set on approval). */
    @Column(name = "delivery_job_id")
    private String deliveryJobId;

    /** Phase 7: when the "rental ends soon" reminder was sent (null = not yet; cleared when an extension is approved). */
    @Column(name = "due_reminder_sent_at")
    private LocalDateTime dueReminderSentAt;

    /** Phase 7: when the Hospital Manager was told about an overdue rental with a pending extension (sent once). */
    @Column(name = "overdue_alert_sent_at")
    private LocalDateTime overdueAlertSentAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
