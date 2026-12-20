package com.equipcare.auth.service;

import com.equipcare.auth.dto.RenterProfileResponse;
import com.equipcare.auth.dto.UpdateRenterProfileRequest;
import com.equipcare.auth.entity.AppUser;
import com.equipcare.auth.entity.RenterProfile;
import com.equipcare.auth.repository.AppUserRepository;
import com.equipcare.auth.repository.RenterProfileRepository;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.common.security.CurrentUserHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Phase 5: the logged-in renter reads and edits THEIR OWN profile.
 * The user id always comes from the login token, so a renter can never change another renter's row
 * (fixes prototype bug #11, where all renters shared one profile).
 */
@Service
public class RenterProfileService {

    private final AppUserRepository appUserRepository;
    private final RenterProfileRepository renterProfileRepository;
    private final Clock clock;

    public RenterProfileService(AppUserRepository appUserRepository,
                                RenterProfileRepository renterProfileRepository,
                                Clock clock) {
        this.appUserRepository = appUserRepository;
        this.renterProfileRepository = renterProfileRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public RenterProfileResponse getMyProfile() {
        String userId = CurrentUserHelper.getCurrentUser().getUserId();
        return toResponse(findUser(userId), findProfile(userId));
    }

    @Transactional
    public RenterProfileResponse updateMyProfile(UpdateRenterProfileRequest request) {
        String userId = CurrentUserHelper.getCurrentUser().getUserId();
        AppUser user = findUser(userId);
        RenterProfile profile = findProfile(userId);
        LocalDateTime now = LocalDateTime.now(clock);

        user.setFullName(request.getFullName().trim());
        user.setPhoneNumber(request.getPhone().trim());
        user.setUpdatedAt(now);

        profile.setOrganizationName(request.getOrganizationName().trim());
        profile.setOrganizationType(emptyToNull(request.getOrganizationType()));
        profile.setAddress(request.getAddress().trim());
        profile.setCity(emptyToNull(request.getCity()));
        profile.setUpdatedAt(now);

        appUserRepository.save(user);
        renterProfileRepository.save(profile);
        return toResponse(user, profile);
    }

    private AppUser findUser(String userId) {
        return appUserRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
    }

    private RenterProfile findProfile(String userId) {
        return renterProfileRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Renter profile", userId));
    }

    private RenterProfileResponse toResponse(AppUser user, RenterProfile profile) {
        return RenterProfileResponse.builder()
                .userId(user.getUserId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhoneNumber())
                .organizationName(profile.getOrganizationName())
                .organizationType(profile.getOrganizationType())
                .address(profile.getAddress())
                .city(profile.getCity())
                .build();
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
