package com.equipcare.logistics.dto;

import com.equipcare.logistics.enums.JobPriority;
import com.equipcare.logistics.enums.JobStatus;
import com.equipcare.logistics.enums.JobType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** A logistics job as React sees it: every column, plus the delivery summary once a driver is assigned. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JobResponse {

    private String jobId;
    private JobType jobType;
    private JobPriority priority;
    private JobStatus status;
    private String rentalId;
    private String rentalRequestId;
    private String returnId;
    private String catalogItemId;
    private String assetId;
    private String equipmentName;
    private String hospitalId;
    private String renterId;
    private String receiverUserId;
    private String pickupAddress;
    private String dropAddress;
    private LocalDate expectedDate;
    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    /** Null while the job is PENDING_ASSIGNMENT. */
    private DeliveryResponse delivery;
}
