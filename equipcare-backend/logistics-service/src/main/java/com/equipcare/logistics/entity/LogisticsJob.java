package com.equipcare.logistics.entity;

import com.equipcare.logistics.enums.JobPriority;
import com.equipcare.logistics.enums.JobStatus;
import com.equipcare.logistics.enums.JobType;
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
 * Table logistics.logistics_job: "please move this rental device". Created by rental-service when a rental
 * is approved (RENTAL_DELIVERY) or a return / recall is started (RETURN_PICKUP).
 * Equipment name and addresses are snapshots, so the lists never need calls to other services.
 */
@Entity
@Table(name = "logistics_job")
@Getter
@Setter
@NoArgsConstructor
public class LogisticsJob {

    @Id
    @Column(name = "job_id")
    private String jobId;

    @Enumerated(EnumType.STRING)
    @Column(name = "job_type", nullable = false)
    private JobType jobType;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false)
    private JobPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private JobStatus status;

    @Column(name = "rental_id", nullable = false)
    private String rentalId;

    @Column(name = "rental_request_id")
    private String rentalRequestId;

    /** Only for RETURN_PICKUP. */
    @Column(name = "return_id")
    private String returnId;

    @Column(name = "catalog_item_id")
    private String catalogItemId;

    @Column(name = "asset_id", nullable = false)
    private String assetId;

    @Column(name = "equipment_name")
    private String equipmentName;

    /** The owning hospital of the device. */
    @Column(name = "hospital_id")
    private String hospitalId;

    @Column(name = "renter_id", nullable = false)
    private String renterId;

    /** Who receives the device and holds the OTP: the renter for a delivery; null = the owning Hospital Manager. */
    @Column(name = "receiver_user_id")
    private String receiverUserId;

    @Column(name = "pickup_address")
    private String pickupAddress;

    @Column(name = "drop_address")
    private String dropAddress;

    @Column(name = "expected_date")
    private LocalDate expectedDate;

    @Column(name = "notes")
    private String notes;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
