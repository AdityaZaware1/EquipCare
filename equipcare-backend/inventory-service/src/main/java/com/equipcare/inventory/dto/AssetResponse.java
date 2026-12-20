package com.equipcare.inventory.dto;

import com.equipcare.inventory.enums.AssetCondition;
import com.equipcare.inventory.enums.CalibrationStatus;
import com.equipcare.inventory.enums.CustodyStatus;
import com.equipcare.inventory.enums.InspectionStatus;
import com.equipcare.inventory.enums.MaintenanceStatus;
import com.equipcare.inventory.enums.OperationalStatus;
import com.equipcare.inventory.enums.PoolType;
import com.equipcare.inventory.enums.SanitizationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * An equipment asset as React sees it (model and category details are copied in, so React
 * needs only one call). Hospital names are NOT included: React looks them up from /api/org/hospitals.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssetResponse {

    private String assetId;
    private String modelId;
    private String equipmentName;
    private String manufacturer;
    private String modelNumber;
    private String categoryId;
    private String categoryName;
    private String categoryCode;
    private String serialNumber;
    private String currentHospitalId;
    private String locationLabel;
    private PoolType poolType;
    private String designatedReserveHospitalId;

    // Worked out from poolType (not stored in the database).
    private boolean shareable;
    private boolean rentable;
    private boolean emergencyReserve;

    private OperationalStatus operationalStatus;
    private MaintenanceStatus maintenanceStatus;
    private CalibrationStatus calibrationStatus;
    private InspectionStatus inspectionStatus;
    private SanitizationStatus sanitizationStatus;
    private AssetCondition condition;
    private CustodyStatus custodyStatus;
    private boolean maintenanceRequired;
    private boolean calibrationRequired;
    private boolean inspectionRequired;
    private Integer maintenanceIntervalDays;
    private Integer calibrationIntervalDays;
    private LocalDate purchaseDate;
    private BigDecimal purchaseCost;
    private String supplierName;
    private LocalDate warrantyExpiryDate;
    private String invoiceReference;
    private LocalDate lastMaintenanceDate;
    private LocalDate nextMaintenanceDate;
    private LocalDate lastCalibrationDate;
    private LocalDate nextCalibrationDate;
    private LocalDate lastInspectionDate;
    private LocalDate lastSanitizedDate;

    /** True = the asset must not be used on a patient right now (see AssetReadinessRules). */
    private boolean maintenanceBlocked;

    /** Can it be shared with another hospital right now, and if not, why (see EligibilityService)? */
    private EligibilityResponse eligibility;

    private LocalDateTime createdAt;
}
