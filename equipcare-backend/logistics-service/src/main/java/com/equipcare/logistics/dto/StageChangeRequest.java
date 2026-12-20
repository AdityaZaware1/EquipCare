package com.equipcare.logistics.dto;

import com.equipcare.logistics.enums.DeliveryStage;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of POST /api/logistics/deliveries/{deliveryId}/stage: the next stage (never DELIVERED). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StageChangeRequest {

    @NotNull
    private DeliveryStage stage;
}
