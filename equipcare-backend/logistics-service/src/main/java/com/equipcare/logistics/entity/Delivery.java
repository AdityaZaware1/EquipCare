package com.equipcare.logistics.entity;

import com.equipcare.logistics.enums.DeliveryStage;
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
 * Table logistics.delivery: the trip of one job (driver, vehicle, stage) and its OTP handover.
 * otpHash is a BCrypt hash: the OTP itself is never stored and never sent in any response.
 */
@Entity
@Table(name = "delivery")
@Getter
@Setter
@NoArgsConstructor
public class Delivery {

    @Id
    @Column(name = "delivery_id")
    private String deliveryId;

    @Column(name = "job_id", nullable = false, unique = true)
    private String jobId;

    @Column(name = "personnel_id", nullable = false)
    private String personnelId;

    @Column(name = "vehicle_number", nullable = false)
    private String vehicleNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "stage", nullable = false)
    private DeliveryStage stage;

    @Column(name = "expected_arrival_at")
    private LocalDateTime expectedArrivalAt;

    @Column(name = "otp_hash")
    private String otpHash;

    @Column(name = "otp_sent_at")
    private LocalDateTime otpSentAt;

    @Column(name = "otp_failed_attempts", nullable = false)
    private int otpFailedAttempts;

    @Column(name = "otp_verified_at")
    private LocalDateTime otpVerifiedAt;

    @Column(name = "notes")
    private String notes;

    @Column(name = "dispatched_at", nullable = false)
    private LocalDateTime dispatchedAt;

    @Column(name = "delivered_at")
    private LocalDateTime deliveredAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
