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

/** Body of POST /api/auth/register (an external renter signs up). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterRequest {

    @NotBlank
    @Size(min = 2, max = 120)
    private String fullName;

    @NotBlank
    @Size(min = 2, max = 150)
    private String organizationName;

    @NotBlank
    @Size(max = ValidationConstants.EMAIL_MAX_LENGTH)
    @Pattern(regexp = ValidationConstants.EMAIL_REGEX, message = ValidationConstants.EMAIL_MESSAGE)
    @JsonDeserialize(using = TrimToNullDeserializer.class)
    private String email;

    @NotBlank
    @Pattern(regexp = ValidationConstants.PHONE_REGEX, message = ValidationConstants.PHONE_MESSAGE)
    @JsonDeserialize(using = TrimToNullDeserializer.class)
    private String phoneNumber;

    @NotBlank
    @Size(min = 5, max = 300)
    private String address;

    @NotBlank
    @Size(min = 6, max = 100)
    private String password;
}
