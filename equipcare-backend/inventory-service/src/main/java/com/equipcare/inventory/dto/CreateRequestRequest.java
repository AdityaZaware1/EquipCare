package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.RequestPriority;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Body of POST /api/inventory/requests (Hospital Manager).
 * The hospital is NOT in the body: it always comes from the login token.
 * The maximum quantity (app.request.max-quantity) is checked in EquipmentRequestService.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateRequestRequest {

    @NotBlank
    private String modelId;

    @NotNull
    @Min(1)
    private Integer quantity;

    /** Optional. Empty = NORMAL. */
    private RequestPriority priority;

    @NotBlank
    @Size(max = 500)
    private String purpose;

    /** Optional, not in the past. Empty = today + app.request.default-required-days. */
    private LocalDate requiredBy;

    @Size(max = 1000)
    private String specialSpecifications;

    @Size(max = 1000)
    private String notes;
}
