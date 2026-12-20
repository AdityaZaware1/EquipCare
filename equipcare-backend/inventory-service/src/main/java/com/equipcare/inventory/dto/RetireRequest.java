package com.equipcare.inventory.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of POST /api/inventory/assets/{assetId}/retire. Empty reason = "End of life". */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RetireRequest {

    @Size(max = 500)
    private String reason;
}
