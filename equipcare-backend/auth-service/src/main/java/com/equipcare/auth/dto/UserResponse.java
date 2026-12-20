package com.equipcare.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** A user as React sees it. The password hash is never sent. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {

    private String userId;
    private String fullName;
    private String email;
    private String phoneNumber;
    private String roleId;
    private String hospitalId;
    private String status;
    private LocalDateTime createdAt;
}
