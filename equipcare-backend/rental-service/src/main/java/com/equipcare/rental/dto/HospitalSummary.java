package com.equipcare.rental.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** The hospital fields rental-service needs from org-service (names and codes for the lists). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HospitalSummary {

    private String hospitalId;
    private String hospitalName;
    private String hospitalCode;
    private String status;
}
