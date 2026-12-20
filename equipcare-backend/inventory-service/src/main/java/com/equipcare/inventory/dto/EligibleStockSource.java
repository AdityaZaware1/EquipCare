package com.equipcare.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/** Eligible assets at one place (one hospital, or the central warehouse when sourceHospitalId is null). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EligibleStockSource {

    private String sourceHospitalId;
    /** Distance from the central warehouse (0 for the warehouse itself, null if unknown). */
    private Integer distanceKm;
    /** How many may be taken from here without breaking the hospital's reserve (central = all). */
    private int safeMaxPick;
    /** For example "Reserve floor: keep 2 of 3". Null when no reserve rule applies. */
    private String reserveNote;
    private List<AssetResponse> assets;
}
