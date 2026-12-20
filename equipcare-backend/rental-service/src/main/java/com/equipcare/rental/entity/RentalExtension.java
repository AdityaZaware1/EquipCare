package com.equipcare.rental.entity;

import com.equipcare.rental.enums.ExtensionStatus;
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
 * Table rental.rental_extension: a renter asks to keep the device longer (fixes prototype bug #18:
 * the prototype changed the contract at once, without the hospital's approval).
 */
@Entity
@Table(name = "rental_extension")
@Getter
@Setter
@NoArgsConstructor
public class RentalExtension {

    @Id
    @Column(name = "extension_id")
    private String extensionId;

    @Column(name = "rental_id", nullable = false)
    private String rentalId;

    @Column(name = "renter_id", nullable = false)
    private String renterId;

    @Column(name = "hospital_id")
    private String hospitalId;

    @Column(name = "requested_end_date", nullable = false)
    private LocalDate requestedEndDate;

    /** The rental's end date when the extension was asked for. */
    @Column(name = "previous_end_date", nullable = false)
    private LocalDate previousEndDate;

    @Column(name = "added_days", nullable = false)
    private int addedDays;

    /** added days x the daily rate snapshot of the rental request. */
    @Column(name = "added_cost", nullable = false)
    private BigDecimal addedCost;

    @Column(name = "reason")
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ExtensionStatus status;

    @Column(name = "decision_notes")
    private String decisionNotes;

    @Column(name = "decided_by")
    private String decidedBy;

    @Column(name = "decided_at")
    private LocalDateTime decidedAt;

    @Column(name = "requested_by", nullable = false)
    private String requestedBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}
