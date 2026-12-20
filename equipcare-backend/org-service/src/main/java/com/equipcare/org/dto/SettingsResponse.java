package com.equipcare.org.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** The platform policies as React sees them. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SettingsResponse {

    private String organizationName;
    private String ownershipModel;
    private Boolean externalRentalEnabled;
    private Boolean autoReturnOnTransfer;
    private Integer calibrationWarningDays;
    private Integer poolRatioFixedReserve;
    private Integer poolRatioInternalSharing;
    private Integer poolRatioRental;
    private String costAllocationPolicy;
    private String centralStorageName;
    private LocalDateTime updatedAt;
    private String updatedBy;
}
