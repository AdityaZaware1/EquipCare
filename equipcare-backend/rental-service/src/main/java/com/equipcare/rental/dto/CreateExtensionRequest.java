package com.equipcare.rental.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** Body of POST /api/rental/rentals/{rentalId}/extensions (renter). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateExtensionRequest {

    @NotNull
    private LocalDate newEndDate;

    @Size(max = 1000)
    private String reason;
}
