package com.equipcare.rental.dto;

import com.equipcare.rental.enums.RecallUrgency;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of POST /api/rental/rentals/{rentalId}/recall (owning Hospital Manager). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateRecallRequest {

    @NotBlank
    @Size(max = 1000)
    private String reason;

    @NotNull
    private RecallUrgency urgency;

    @Size(max = 1000)
    private String notes;
}
