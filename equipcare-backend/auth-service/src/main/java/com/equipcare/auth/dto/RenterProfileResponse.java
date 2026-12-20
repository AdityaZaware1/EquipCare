package com.equipcare.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** The renter profile page: user details (app_user) + renter details (renter_profile) in one object. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RenterProfileResponse {

    private String userId;
    private String fullName;
    private String email;
    private String phone;
    private String organizationName;
    private String organizationType;
    private String address;
    private String city;
}
