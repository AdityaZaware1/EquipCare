package com.equipcare.rental.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * A rental-pool asset as inventory-service sends it (GET /api/inventory/rental-pool/assets).
 * Enum values are kept as plain text: rental-service only compares them with RentalConstants.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RentalAssetView {

    private String assetId;
    private String modelId;
    private String modelName;
    private String modelNumber;
    private String manufacturer;
    private String categoryName;
    private String serialNumber;
    private String hospitalId;
    private String operationalStatus;
    private boolean maintenanceBlocked;
    private String sanitizationStatus;
    private String condition;
    private LocalDate lastSanitizedDate;
    private LocalDate nextCalibrationDate;
    private LocalDate nextMaintenanceDate;
}
