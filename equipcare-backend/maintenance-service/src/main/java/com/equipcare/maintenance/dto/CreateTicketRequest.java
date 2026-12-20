package com.equipcare.maintenance.dto;

import com.equipcare.common.constants.ValidationConstants;
import com.equipcare.common.validation.TrimToNullDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** Body of POST /api/maintenance/tickets (Hospital Manager: asset of their hospital; renter: device of their own ACTIVE rental). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateTicketRequest {

    @NotBlank
    @Size(max = 30)
    private String assetId;

    @NotBlank
    @Size(max = 200)
    private String issue;

    @Size(max = 1000)
    private String description;

    private LocalDate expectedDate;

    /** Optional: checked only when filled in (empty text becomes null). */
    @Pattern(regexp = ValidationConstants.PHONE_REGEX, message = ValidationConstants.PHONE_MESSAGE)
    @JsonDeserialize(using = TrimToNullDeserializer.class)
    private String contactPhone;

    /** Phase 6, renters only (optional): the rental the device belongs to. */
    @Size(max = 30)
    private String rentalId;
}
