package com.equipcare.rental.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Body of POST /api/rental/requests/{requestId}/decision and (Phase 6) POST /api/rental/extensions/{extensionId}/decision
 * (owning Hospital Manager).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RentalDecisionRequest {

    @NotNull
    private Boolean approve;

    /** Required when rejecting. */
    @Size(max = 1000)
    private String notes;
}
