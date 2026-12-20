package com.equipcare.logistics.entity;

import com.equipcare.logistics.enums.SupportCategory;
import com.equipcare.logistics.enums.SupportPriority;
import com.equipcare.logistics.enums.SupportSource;
import com.equipcare.logistics.enums.SupportStatus;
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
 * Table logistics.support_ticket (Phase 7): a problem with a delivery or pickup.
 * Delivery, job, rental, equipment, hospital and renter are filled by the server from the delivery / job,
 * never from what React sends. A ticket never holds OTP data.
 */
@Entity
@Table(name = "support_ticket")
@Getter
@Setter
@NoArgsConstructor
public class SupportTicket {

    @Id
    @Column(name = "ticket_id")
    private String ticketId;

    @Column(name = "delivery_id")
    private String deliveryId;

    @Column(name = "job_id")
    private String jobId;

    @Column(name = "rental_id")
    private String rentalId;

    /** Snapshot of the job's equipment name. */
    @Column(name = "equipment_name")
    private String equipmentName;

    @Column(name = "hospital_id")
    private String hospitalId;

    /** The renter of the delivery / rental (null for a ticket without a delivery or rental). */
    @Column(name = "renter_id")
    private String renterId;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false)
    private SupportCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false)
    private SupportPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private SupportStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false)
    private SupportSource source;

    @Column(name = "subject", nullable = false)
    private String subject;

    @Column(name = "description", nullable = false)
    private String description;

    @Column(name = "raised_by_user_id", nullable = false)
    private String raisedByUserId;

    @Column(name = "raised_by_name")
    private String raisedByName;

    @Column(name = "assigned_to_user_id")
    private String assignedToUserId;

    @Column(name = "assigned_to_name")
    private String assignedToName;

    @Column(name = "resolution_notes")
    private String resolutionNotes;

    @Column(name = "resolved_by")
    private String resolvedBy;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
