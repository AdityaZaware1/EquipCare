package com.equipcare.rental.dto;

import com.equipcare.rental.enums.CatalogStatus;
import com.equipcare.rental.enums.RentalCategory;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * A catalog item as React sees it: rental terms (rental-service) + device details and readiness
 * (inventory-service) + hospital name (org-service), so the catalog page needs one call only.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CatalogItemResponse {

    private String catalogItemId;
    private String assetId;
    private String displayName;
    private RentalCategory rentalCategory;
    private String hospitalId;
    private String hospitalName;
    private String hospitalCode;
    private String modelName;
    private String modelNumber;
    private String manufacturer;
    private String serialNumber;
    private BigDecimal dailyRate;
    private BigDecimal securityDeposit;
    private int minRentalDays;
    private boolean deliveryAvailable;
    private String tag;
    private String description;
    private CatalogStatus catalogStatus;
    private boolean published;
    /** True = a renter can request it right now (see BookabilityChecker). */
    private boolean bookable;
    /** Why it cannot be booked (empty when bookable). */
    private List<String> notBookableReasons;
    private String condition;
    private String sanitizationStatus;
    private LocalDate lastSanitizedDate;
    private LocalDate nextCalibrationDate;
    private LocalDate nextMaintenanceDate;
    /** Only filled for an External Renter: is the item in my cart? */
    private boolean inCart;
}
