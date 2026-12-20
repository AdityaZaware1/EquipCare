package com.equipcare.rental.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** Body of POST /api/rental/rentals/{rentalId}/return (renter). Empty pickupAddress = the delivery address. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateReturnRequest {

    private LocalDate preferredDate;

    @Size(max = 300)
    private String pickupAddress;

    @Size(max = 1000)
    private String reason;
}
