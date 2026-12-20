package com.equipcare.inventory.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of POST /api/inventory/transfers/{transferId}/dispatch. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DispatchRequest {

    /** Optional. Empty = keep the vehicle from the pickup (or the default vehicle). */
    @Size(max = 200)
    private String vehicleDetails;
}
