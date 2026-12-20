package com.equipcare.logistics.dto;

import com.equipcare.logistics.enums.PersonnelStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** A driver as React sees it. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PersonnelResponse {

    private String personnelId;
    private String fullName;
    private String phone;
    private String vehicleNumber;
    private String vehicleType;
    private PersonnelStatus status;
    private String currentJobId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
