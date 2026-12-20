package com.equipcare.inventory.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body with an optional reason: cancel a request, cancel an allocation. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReasonRequest {

    @Size(max = 1000)
    private String reason;
}
