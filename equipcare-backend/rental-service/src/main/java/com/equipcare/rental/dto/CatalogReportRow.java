package com.equipcare.rental.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One row of the "Export Catalog CSV" file (GET /api/rental/reports/hospital/catalog-rows). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CatalogReportRow {

    private String catalogItemId;
    private String assetId;
    private String name;
    private String category;
    /** From inventory-service; empty when inventory-service cannot be reached. */
    private String manufacturer;
    private String statusLabel;
    /** The owning hospital's name. */
    private String location;
    private BigDecimal dailyRate;
}
