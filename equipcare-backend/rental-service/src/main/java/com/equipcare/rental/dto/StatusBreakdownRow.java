package com.equipcare.rental.dto;

import com.equipcare.rental.enums.CatalogStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Branch report: how many of the hospital's catalog items have one status (integer percent of all its catalog items). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatusBreakdownRow {

    private CatalogStatus status;
    private String label;
    private long count;
    private int percent;
}
