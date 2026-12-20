package com.equipcare.maintenance.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** The fields of rental-service's RentalResponse that maintenance-service needs (unknown fields are ignored). */
@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RentalSummary {

    private String rentalId;
    private String assetId;
    private String hospitalId;
    private String renterId;
    private String status;
}
