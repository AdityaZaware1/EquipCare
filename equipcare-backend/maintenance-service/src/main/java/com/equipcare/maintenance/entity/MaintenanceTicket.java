package com.equipcare.maintenance.entity;

import com.equipcare.maintenance.enums.CertifiedCondition;
import com.equipcare.maintenance.enums.TicketSource;
import com.equipcare.maintenance.enums.TicketStatus;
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
 * Table maintenance.maintenance_ticket: a "please repair this" ticket. OPEN -> IN_PROGRESS -> COMPLETED.
 */
@Entity
@Table(name = "maintenance_ticket")
@Getter
@Setter
@NoArgsConstructor
public class MaintenanceTicket {

    @Id
    @Column(name = "ticket_id")
    private String ticketId;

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
    private TicketSource source;

    /** Phase 6 (rentals). */
    @Column(name = "rental_id")
    private String rentalId;

    @Column(name = "raised_by_user_id")
    private String raisedByUserId;

    @Column(name = "raised_by_role")
    private String raisedByRole;

    @Column(name = "contact_phone")
    private String contactPhone;

    @Column(name = "issue")
    private String issue;

    @Column(name = "description")
    private String description;

    @Column(name = "expected_date")
    private LocalDate expectedDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private TicketStatus status;

    @Column(name = "assigned_technician_id")
    private String assignedTechnicianId;

    /** MCERT-000001, issued when the ticket is certified. */
    @Column(name = "certificate_no")
    private String certificateNo;

    @Enumerated(EnumType.STRING)
    @Column(name = "certified_condition")
    private CertifiedCondition certifiedCondition;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    /** 1 - 5, given by the person who raised it. */
    @Column(name = "rating")
    private Integer rating;

    @Column(name = "feedback")
    private String feedback;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
