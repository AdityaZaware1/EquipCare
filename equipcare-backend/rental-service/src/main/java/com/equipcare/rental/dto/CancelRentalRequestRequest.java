package com.equipcare.rental.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of POST /api/rental/requests/{requestId}/cancel. The body and the reason are optional. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CancelRentalRequestRequest {

    @Size(max = 1000)
    private String reason;
}
