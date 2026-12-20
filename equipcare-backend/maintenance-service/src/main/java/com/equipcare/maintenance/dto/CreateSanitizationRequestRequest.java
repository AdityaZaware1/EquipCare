package com.equipcare.maintenance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** Body of POST /api/maintenance/sanitization/requests (Hospital Manager, or a renter for a device of their own ACTIVE rental). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateSanitizationRequestRequest {

    @NotBlank
    @Size(max = 30)
    private String assetId;

    private LocalDate preferredDate;

    @NotBlank
    @Size(max = 500)
    private String reason;

    @Size(max = 1000)
    private String notes;

    /** Phase 6, renters only (optional): the rental the device belongs to. */
    @Size(max = 30)
    private String rentalId;
}
