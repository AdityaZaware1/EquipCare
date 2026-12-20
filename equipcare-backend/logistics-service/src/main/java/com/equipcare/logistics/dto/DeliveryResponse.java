package com.equipcare.logistics.dto;

import com.equipcare.logistics.enums.DeliveryStage;
import com.equipcare.logistics.enums.JobStatus;
import com.equipcare.logistics.enums.JobType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * A delivery as React sees it: every column EXCEPT the OTP hash, plus driver, job and timeline details.
 * The OTP itself is never part of any response.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryResponse {

    private String deliveryId;
    private String jobId;
    private String personnelId;
    private String vehicleNumber;
    private DeliveryStage stage;
    private int stageNumber;
    private LocalDateTime expectedArrivalAt;
    private LocalDateTime otpSentAt;
    private int otpFailedAttempts;
    private boolean otpLocked;
    private LocalDateTime otpVerifiedAt;
    private String notes;
    private LocalDateTime dispatchedAt;
    private LocalDateTime deliveredAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ---- From the driver ----
    private String driverName;
    private String driverPhone;

    // ---- From the job ----
    private JobType jobType;
    private JobStatus jobStatus;
    private String rentalId;
    private String returnId;
    private String assetId;
    private String hospitalId;
    private String renterId;
    private String equipmentName;
    private String pickupAddress;
    private String dropAddress;

    private List<TimelineStep> timeline;
}
