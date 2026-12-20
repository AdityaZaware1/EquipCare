package com.equipcare.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * The part of org-service's HospitalResponse that inventory-service needs
 * (answer of GET /api/org/hospitals/{hospitalId}). Extra JSON fields are ignored.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HospitalSummary {

    private String hospitalId;
    private String hospitalName;
    private String hospitalCode;
    private String status;
    /** Used to sort the eligible-stock sources (nearest first). */
    private Integer distanceFromCentralKm;
}
