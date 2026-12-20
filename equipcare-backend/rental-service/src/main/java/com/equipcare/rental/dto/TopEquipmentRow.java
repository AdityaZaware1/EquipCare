package com.equipcare.rental.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Branch report: one of the devices that earned the most. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TopEquipmentRow {

    private String catalogItemId;
    private String name;
    private long rentals;
    private BigDecimal revenue;
}
