package com.equipcare.rental.dto;

import com.equipcare.rental.enums.RentalCategory;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Branch report: how many catalog items of the hospital are in one rental category. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryDistributionRow {

    private RentalCategory category;
    private long count;
    private int percent;
}
