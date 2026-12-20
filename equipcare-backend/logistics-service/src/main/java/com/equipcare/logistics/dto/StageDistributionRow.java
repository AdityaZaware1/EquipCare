package com.equipcare.logistics.dto;

import com.equipcare.logistics.enums.DeliveryStage;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** How many deliveries are in one stage, and their share of all deliveries (integer percent). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StageDistributionRow {

    private DeliveryStage stage;
    private String label;
    private long count;
    private int percent;
}
