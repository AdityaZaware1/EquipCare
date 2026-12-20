package com.equipcare.rental.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Branch report: rental revenue and number of rentals of one month (by rental start date). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MonthlyRevenueRow {

    /** For example "2026-07". */
    private String month;
    /** For example "Jul". */
    private String label;
    private BigDecimal revenue;
    private long rentals;
}
