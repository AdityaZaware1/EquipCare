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

/** Body of PUT /api/auth/users/{userId}. Email and password are NOT changed here. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateUserRequest {

    @NotBlank
    @Size(min = 2, max = 120)
    private String fullName;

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
}
