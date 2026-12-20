package com.equipcare.org.dto;

import com.equipcare.common.constants.ValidationConstants;
import com.equipcare.common.validation.TrimToNullDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of POST and PUT /api/org/hospitals. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HospitalRequest {

    @NotBlank
    @Size(max = 150)
    private String hospitalName;

    /** Short unique code. Saved in uppercase. */
    @NotBlank
    @Size(max = 20)
    private String hospitalCode;

    @NotBlank
    @Size(max = 300)
    private String address;

    @NotBlank
    @Size(max = 100)
    private String city;

    @NotBlank
    @Size(max = 100)
    private String state;

    /** Optional: checked only when filled in (empty text becomes null). */
    @Pattern(regexp = ValidationConstants.PHONE_REGEX, message = ValidationConstants.PHONE_MESSAGE)
    @JsonDeserialize(using = TrimToNullDeserializer.class)
    private String contactPhone;

    /** Optional: checked only when filled in (empty text becomes null). */
    @Size(max = ValidationConstants.EMAIL_MAX_LENGTH)
    @Pattern(regexp = ValidationConstants.EMAIL_REGEX, message = ValidationConstants.EMAIL_MESSAGE)
    @JsonDeserialize(using = TrimToNullDeserializer.class)
    private String email;

    /** Optional. If empty, the default from application.yml is used. */
    @Min(0)
    private Integer distanceFromCentralKm;
}
