package com.equipcare.org.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of PUT /api/org/settings (Platform Policies). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SettingsRequest {

    @NotBlank
    @Size(max = 150)
    private String organizationName;

    @NotBlank
    @Size(max = 50)
    private String ownershipModel;

    @NotNull
    private Boolean externalRentalEnabled;

    @NotNull
    private Boolean autoReturnOnTransfer;

    @NotNull
    @Min(1)
    private Integer calibrationWarningDays;

    @NotNull
    @Min(0)
    @Max(100)
    private Integer poolRatioFixedReserve;

    @NotNull
    @Min(0)
    @Max(100)
    private Integer poolRatioInternalSharing;

    @NotNull
    @Min(0)
    @Max(100)
    private Integer poolRatioRental;

    @NotBlank
    @Size(max = 50)
    private String costAllocationPolicy;

    @NotBlank
    @Size(max = 150)
    private String centralStorageName;
}
