package com.equipcare.rental.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One hospital from org-service (GET /api/org/hospitals/{id}): used for the pickup / drop address of a job. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HospitalDetails {

    private String hospitalId;
    private String hospitalName;
    private String hospitalCode;
    private String address;
    private String city;
    private String state;
}
