package com.equipcare.rental.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of the callbacks from logistics-service. returnId is set only for a return pickup. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RentalCallbackRequest {

    private String returnId;
}
