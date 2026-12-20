package com.equipcare.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * The part of org-service's HospitalResponse that auth-service needs
 * (answer of GET /api/org/hospitals/{hospitalId}). Extra JSON fields are ignored.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class HospitalSummary {

    private String hospitalId;
    private String hospitalName;
    private String status;
}
