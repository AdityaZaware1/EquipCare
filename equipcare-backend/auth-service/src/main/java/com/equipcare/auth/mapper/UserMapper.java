package com.equipcare.auth.mapper;

import com.equipcare.auth.dto.UserResponse;
import com.equipcare.auth.entity.AppUser;

/**
 * Converts database entities into the JSON objects (DTOs) sent to React.
 * Written by hand on purpose: easy to read and easy to debug.
 */
public final class UserMapper {

    private UserMapper() {
    }

    public static UserResponse toUserResponse(AppUser user) {
        return UserResponse.builder()
                .userId(user.getUserId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .roleId(user.getRoleId())
                .hospitalId(user.getHospitalId())
                .status(user.getStatus().name())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
