package com.equipcare.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** A category as React sees it, with how many models and assets use it. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryResponse {

    private String categoryId;
    private String categoryName;
    private String categoryCode;
    private String description;
    private boolean calibrationApplicable;
    private boolean maintenanceApplicable;
    private int defaultMaintenanceIntervalDays;
    private int defaultCalibrationIntervalDays;
    private int poolSplitFixedPct;
    private int poolSplitSharingPct;
    private int poolSplitRentalPct;
    private String status;
    private long modelCount;
    private long assetCount;
    private LocalDateTime createdAt;
}
