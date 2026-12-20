package com.equipcare.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * Can this asset be shared with another hospital right now? If not, reasons says why
 * (for example "Calibration: EXPIRED"). Built by EligibilityService.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EligibilityResponse {

    private boolean eligible;

    @Builder.Default
    private List<String> reasons = new ArrayList<>();
}
