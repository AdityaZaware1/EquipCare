package com.equipcare.logistics.dto;

import com.equipcare.common.constants.ValidationConstants;
import com.equipcare.common.validation.TrimToNullDeserializer;
import com.equipcare.logistics.enums.PersonnelStatus;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of POST /api/logistics/personnel and PUT /api/logistics/personnel/{id}. Status empty = AVAILABLE. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PersonnelRequest {

    @NotBlank
    @Size(max = 120)
    private String fullName;

    @NotBlank
    @Pattern(regexp = ValidationConstants.PHONE_REGEX, message = ValidationConstants.PHONE_MESSAGE)
    @JsonDeserialize(using = TrimToNullDeserializer.class)
    private String phone;

    @NotBlank
    @Size(max = 30)
    private String vehicleNumber;

    @Size(max = 80)
    private String vehicleType;

    private PersonnelStatus status;
}
