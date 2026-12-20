package com.equipcare.auth.controller;

import com.equipcare.auth.dto.RenterProfileResponse;
import com.equipcare.auth.dto.UpdateRenterProfileRequest;
import com.equipcare.auth.service.RenterProfileService;
import com.equipcare.common.constants.RoleConstants;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Phase 5: the external renter's own profile page. */
@RestController
@RequestMapping("/api/auth/me/profile")
@PreAuthorize(RoleConstants.IS_EXTERNAL_RENTER)
public class RenterProfileController {

    private final RenterProfileService renterProfileService;

    public RenterProfileController(RenterProfileService renterProfileService) {
        this.renterProfileService = renterProfileService;
    }

    @GetMapping
    public RenterProfileResponse getMyProfile() {
        return renterProfileService.getMyProfile();
    }

    @PutMapping
    public RenterProfileResponse updateMyProfile(@Valid @RequestBody UpdateRenterProfileRequest request) {
        return renterProfileService.updateMyProfile(request);
    }
}
