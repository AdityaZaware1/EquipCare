package com.equipcare.logistics.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One month of the logistics report trend: deliveries and return pickups completed (by delivered_at). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MonthlyDeliveryTrend {

    /** For example "2026-07". */
    private String month;
    /** For example "Jul". */
    private String label;
    private long deliveries;
    private long returnPickups;
}
