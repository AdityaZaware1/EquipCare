package com.equipcare.org.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** A hospital as React sees it. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HospitalResponse {

    private String hospitalId;
    private String hospitalName;
    private String hospitalCode;
    private String address;
    private String city;
    private String state;
    private String contactPhone;
    private String email;
    private Integer distanceFromCentralKm;
    private String status;
    private LocalDateTime createdAt;
}
