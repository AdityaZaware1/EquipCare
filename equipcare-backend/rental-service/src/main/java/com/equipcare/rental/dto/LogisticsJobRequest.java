package com.equipcare.rental.dto;

import com.equipcare.rental.enums.LogisticsJobPriority;
import com.equipcare.rental.enums.LogisticsJobType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** Body sent to logistics-service: POST /api/logistics/jobs. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LogisticsJobRequest {

    private LogisticsJobType jobType;
    private LogisticsJobPriority priority;
    private String rentalId;
    private String rentalRequestId;
    private String returnId;
    private String catalogItemId;
    private String assetId;
    private String equipmentName;
    private String hospitalId;
    private String renterId;
    /** The renter for a delivery; null for a return pickup (the owning Hospital Manager receives it). */
    private String receiverUserId;
    private String pickupAddress;
    private String dropAddress;
    private LocalDate expectedDate;
    private String notes;
}
