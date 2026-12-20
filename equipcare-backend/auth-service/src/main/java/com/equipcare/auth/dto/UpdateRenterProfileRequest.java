package com.equipcare.auth.dto;

import com.equipcare.common.constants.ValidationConstants;
import com.equipcare.common.validation.TrimToNullDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of PUT /api/auth/me/profile. The email is NOT editable (it is the login id). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateRenterProfileRequest {

    @NotBlank
    @Size(min = 2, max = 120)
    private String fullName;

    @NotBlank
    @Pattern(regexp = ValidationConstants.PHONE_REGEX, message = ValidationConstants.PHONE_MESSAGE)
    @JsonDeserialize(using = TrimToNullDeserializer.class)
    private String phone;

    @NotBlank
    @Size(min = 2, max = 150)
    private String organizationName;

    @Size(max = 60)
    private String organizationType;

    @NotBlank
    @Size(min = 5, max = 300)
    private String address;

    @Size(max = 80)
    private String city;
}
