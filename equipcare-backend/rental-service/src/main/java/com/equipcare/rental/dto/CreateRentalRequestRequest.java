package com.equipcare.rental.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** Body of POST /api/rental/requests (External Renter). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateRentalRequestRequest {

    @NotBlank
    private String catalogItemId;

    @NotNull
    private LocalDate startDate;

    @NotNull
    private LocalDate endDate;

    /** Optional: empty = the renter's name (same as the prototype). */
    @Size(max = 150)
    private String facilityName;

    /** Where logistics delivers the device (Phase 6). Required only when the item offers delivery. */
    @Size(max = 300)
    private String deliveryAddress;

    @Size(max = 1000)
    private String notes;
}
