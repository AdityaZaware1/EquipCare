package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.AssetCondition;
import com.equipcare.inventory.enums.OperationalStatus;
import com.equipcare.inventory.enums.SanitizationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * A rental-pool asset as renters and rental-service may see it.
 * On purpose WITHOUT costs, invoices or supplier: renters must not see internal purchase data.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RentalAssetView {

    private String assetId;
    private String modelId;
    /** The model's equipment name, for example "MRI Scanner". */
    private String modelName;
    /** The model number, for example "MRI-X200" (extra field, handy for the catalog cards). */
    private String modelNumber;
    private String manufacturer;
    private String categoryName;
    private String serialNumber;
    /** The hospital that owns the device now. Null = central warehouse. */
    private String hospitalId;
    private OperationalStatus operationalStatus;
    private boolean maintenanceBlocked;
    private SanitizationStatus sanitizationStatus;
    private AssetCondition condition;
    private LocalDate lastSanitizedDate;
    private LocalDate nextCalibrationDate;
    private LocalDate nextMaintenanceDate;
}
