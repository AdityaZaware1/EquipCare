package com.equipcare.org.mapper;

import com.equipcare.org.dto.HospitalResponse;
import com.equipcare.org.entity.Hospital;

/** Converts a Hospital entity into the JSON object sent to React. */
public final class HospitalMapper {

    private HospitalMapper() {
    }

    public static HospitalResponse toHospitalResponse(Hospital hospital) {
        return HospitalResponse.builder()
                .hospitalId(hospital.getHospitalId())
                .hospitalName(hospital.getHospitalName())
                .hospitalCode(hospital.getHospitalCode())
                .address(hospital.getAddress())
                .city(hospital.getCity())
                .state(hospital.getState())
                .contactPhone(hospital.getContactPhone())
                .email(hospital.getEmail())
                .distanceFromCentralKm(hospital.getDistanceFromCentralKm())
                .status(hospital.getStatus().name())
                .createdAt(hospital.getCreatedAt())
                .build();
    }
}
