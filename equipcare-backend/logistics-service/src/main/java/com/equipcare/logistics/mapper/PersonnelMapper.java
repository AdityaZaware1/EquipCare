package com.equipcare.logistics.mapper;

import com.equipcare.logistics.dto.PersonnelResponse;
import com.equipcare.logistics.entity.DeliveryPersonnel;

/** Converts a driver into the JSON object (DTO) sent to React. */
public final class PersonnelMapper {

    private PersonnelMapper() {
    }

    public static PersonnelResponse toResponse(DeliveryPersonnel person) {
        return PersonnelResponse.builder()
                .personnelId(person.getPersonnelId())
                .fullName(person.getFullName())
                .phone(person.getPhone())
                .vehicleNumber(person.getVehicleNumber())
                .vehicleType(person.getVehicleType())
                .status(person.getStatus())
                .currentJobId(person.getCurrentJobId())
                .createdAt(person.getCreatedAt())
                .updatedAt(person.getUpdatedAt())
                .build();
    }
}
