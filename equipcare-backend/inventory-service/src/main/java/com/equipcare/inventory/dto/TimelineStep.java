package com.equipcare.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** One step of the transfer timeline, for example { step: "IN_TRANSIT", label: "In Transit", done: true }. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TimelineStep {

    private String step;
    private String label;
    private boolean done;
    /** When the step happened (null when not done yet). */
    private LocalDateTime at;
}
