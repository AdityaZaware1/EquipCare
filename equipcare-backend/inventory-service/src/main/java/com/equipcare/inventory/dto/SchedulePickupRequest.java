package com.equipcare.inventory.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** Body of POST /api/inventory/transfers/{transferId}/schedule-pickup. Both fields are optional. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SchedulePickupRequest {

    /** Empty = app.transfer.default-vehicle. */
    @Size(max = 200)
    private String vehicleDetails;

    /** Empty = today. */
    private LocalDate pickupDate;
}
