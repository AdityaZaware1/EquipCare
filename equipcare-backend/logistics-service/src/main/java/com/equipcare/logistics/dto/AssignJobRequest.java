package com.equipcare.logistics.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Body of POST /api/logistics/jobs/{jobId}/assign. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssignJobRequest {

    @NotBlank
    private String personnelId;

    /** Optional: empty = the driver's own vehicle. */
    @Size(max = 30)
    private String vehicleNumber;

    private LocalDateTime expectedArrivalAt;

    @Size(max = 1000)
    private String notes;
}
