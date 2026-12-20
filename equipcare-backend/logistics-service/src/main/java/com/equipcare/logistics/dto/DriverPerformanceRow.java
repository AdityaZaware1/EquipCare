package com.equipcare.logistics.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One driver in the logistics report: finished deliveries and deliveries still on the road. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DriverPerformanceRow {

    private String personnelId;
    private String fullName;
    private long completed;
    private long active;
}
