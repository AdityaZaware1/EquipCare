package com.equipcare.auth.dto;

import com.equipcare.auth.enums.UserStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of PATCH /api/auth/users/{userId}/status, for example { "status": "INACTIVE" }. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UpdateUserStatusRequest {

    @NotNull
    private UserStatus status;
}
