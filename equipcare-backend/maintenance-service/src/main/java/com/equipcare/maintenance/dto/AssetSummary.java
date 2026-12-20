package com.equipcare.maintenance.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** The fields of inventory-service's AssetResponse that maintenance-service needs (unknown fields are ignored). */
@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssetSummary {

    private String assetId;
    private String equipmentName;
    private String serialNumber;
    private String currentHospitalId;
    private String operationalStatus;
    private String condition;
    private LocalDate nextCalibrationDate;
}
