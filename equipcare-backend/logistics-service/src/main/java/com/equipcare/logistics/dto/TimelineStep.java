package com.equipcare.logistics.dto;

import com.equipcare.logistics.enums.DeliveryStage;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One line of the 5-step delivery timeline shown in React. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TimelineStep {

    private DeliveryStage stage;
    private String label;
    private boolean done;
}
