package com.equipcare.maintenance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of POST /api/maintenance/internal/post-return (rental-service, when a Hospital Manager confirms a return). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PostReturnRequest {

    @NotBlank
    private String assetId;

    @NotBlank
    private String hospitalId;

    @NotBlank
    @Size(max = 30)
    private String rentalId;

    /** EXCELLENT / GOOD / FAIR / DAMAGED, as seen by the Hospital Manager. */
    @Size(max = 30)
    private String condition;

    @Size(max = 1000)
    private String notes;
}
