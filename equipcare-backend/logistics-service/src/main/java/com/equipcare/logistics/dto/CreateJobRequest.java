package com.equipcare.logistics.dto;

import com.equipcare.logistics.enums.JobPriority;
import com.equipcare.logistics.enums.JobType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** Body of POST /api/logistics/jobs (sent by rental-service when a rental is approved or a return starts). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateJobRequest {

    @NotNull
    private JobType jobType;

    @NotNull
    private JobPriority priority;

    @NotBlank
    private String rentalId;

    private String rentalRequestId;

    /** Required for RETURN_PICKUP. */
    private String returnId;

    private String catalogItemId;

    @NotBlank
    private String assetId;

    @Size(max = 150)
    private String equipmentName;

    private String hospitalId;

    @NotBlank
    private String renterId;

    /** Required for RENTAL_DELIVERY (the renter). Empty for a return pickup (the Hospital Manager receives it). */
    private String receiverUserId;

    @Size(max = 300)
    private String pickupAddress;

    @Size(max = 300)
    private String dropAddress;

    private LocalDate expectedDate;

    @Size(max = 1000)
    private String notes;
}
