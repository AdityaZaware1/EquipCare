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

/** Body of POST /api/auth/users (Group Admin creates an employee). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateUserRequest {

    @NotBlank
    @Size(min = 2, max = 120)
    private String fullName;

    @NotBlank
    @Size(max = ValidationConstants.EMAIL_MAX_LENGTH)
    @Pattern(regexp = ValidationConstants.EMAIL_REGEX, message = ValidationConstants.EMAIL_MESSAGE)
    @JsonDeserialize(using = TrimToNullDeserializer.class)
    private String email;

    /** Optional: checked only when filled in (empty text becomes null). */
    @Pattern(regexp = ValidationConstants.PHONE_REGEX, message = ValidationConstants.PHONE_MESSAGE)
    @JsonDeserialize(using = TrimToNullDeserializer.class)
    private String phoneNumber;

    @NotBlank
    @Size(max = 30)
    private String roleId;

    /** Optional. Empty = central organization. */
    @Size(max = 20)
    private String hospitalId;

    @NotBlank
    @Size(min = 6, max = 100)
    private String password;
}
