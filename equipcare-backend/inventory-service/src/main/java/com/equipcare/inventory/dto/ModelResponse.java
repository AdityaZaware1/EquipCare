package com.equipcare.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** A model as React sees it, with its category name/code and how many assets it has. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModelResponse {

    private String modelId;
    private String categoryId;
    private String categoryName;
    private String categoryCode;
    private String equipmentName;
    private String manufacturer;
    private String modelNumber;
    private String description;
    private String specifications;
    private Integer defaultLifespanYears;
    private Integer defaultMaintenanceIntervalDays;
    private Integer defaultCalibrationIntervalDays;
    private String status;
    private long assetCount;
    private LocalDateTime createdAt;
}
