package com.equipcare.auth.service;

import com.equipcare.auth.constants.AuthConstants;
import com.equipcare.auth.dto.LoginRequest;
import com.equipcare.auth.dto.LoginResponse;
import com.equipcare.auth.dto.RegisterRequest;
import com.equipcare.auth.dto.UserResponse;
import com.equipcare.auth.entity.AppUser;
import com.equipcare.auth.entity.RenterProfile;
import com.equipcare.auth.enums.KycStatus;
import com.equipcare.auth.enums.UserStatus;
import com.equipcare.auth.mapper.UserMapper;
import com.equipcare.auth.repository.AppUserRepository;
import com.equipcare.auth.repository.RenterProfileRepository;
import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ForbiddenException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.common.exception.UnauthorizedException;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.common.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

/**
 * Business rules for login, sign up (external renters) and "who am I".
 */
@Service
public class AuthService {

    private static final String EMAIL_SIGN = "@";

    private final AppUserRepository appUserRepository;
    private final RenterProfileRepository renterProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Clock clock;

    public AuthService(AppUserRepository appUserRepository,
                       RenterProfileRepository renterProfileRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       Clock clock) {
        this.appUserRepository = appUserRepository;
        this.renterProfileRepository = renterProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.clock = clock;
    }

    /**
     * Checks the login details and returns a JWT token.
     * Wrong id or password -> 401. Correct password but INACTIVE account -> 403.
     */
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest loginRequest) {
        AppUser user = findUserByLoginId(loginRequest.getLoginId())
                .orElseThrow(() -> new UnauthorizedException(AuthConstants.INVALID_LOGIN_MESSAGE));

        boolean passwordMatches = passwordEncoder.matches(loginRequest.getPassword(), user.getPasswordHash());
        if (!passwordMatches) {
            throw new UnauthorizedException(AuthConstants.INVALID_LOGIN_MESSAGE);
        }

        if (user.getStatus() == UserStatus.INACTIVE) {
            throw new ForbiddenException(AuthConstants.INACTIVE_ACCOUNT_MESSAGE);
        }

        AuthenticatedUser tokenUser = new AuthenticatedUser(
                user.getUserId(), user.getRoleId(), user.getHospitalId(), user.getFullName());
        String token = jwtService.createToken(tokenUser);

        return new LoginResponse(token, UserMapper.toUserResponse(user));
    }

    /** Creates a new external renter account (role ROLE-EXTERNAL) and its renter profile. */
    @Transactional
    public UserResponse register(RegisterRequest registerRequest) {
        String email = normalizeEmail(registerRequest.getEmail());
        if (appUserRepository.existsByEmail(email)) {
            throw new BusinessException(AuthConstants.DUPLICATE_EMAIL_MESSAGE);
        }

        LocalDateTime now = LocalDateTime.now(clock);
        String newUserId = String.format(AuthConstants.RENTER_ID_FORMAT, appUserRepository.getNextRenterNumber());

        AppUser renter = new AppUser();
        renter.setUserId(newUserId);
        renter.setFullName(registerRequest.getFullName().trim());
        renter.setEmail(email);
        renter.setPhoneNumber(registerRequest.getPhoneNumber().trim());
        renter.setPasswordHash(passwordEncoder.encode(registerRequest.getPassword()));
        renter.setRoleId(RoleConstants.EXTERNAL_RENTER);
        renter.setHospitalId(null);
        renter.setStatus(UserStatus.ACTIVE);
        renter.setCreatedAt(now);
        renter.setUpdatedAt(now);
        appUserRepository.save(renter);

        RenterProfile profile = new RenterProfile();
        profile.setUserId(newUserId);
        profile.setOrganizationName(registerRequest.getOrganizationName().trim());
        profile.setAddress(registerRequest.getAddress().trim());
        // Same as the prototype: KYC is verified automatically for now.
        profile.setKycStatus(KycStatus.VERIFIED);
        profile.setCreatedAt(now);
        renterProfileRepository.save(profile);

        return UserMapper.toUserResponse(renter);
    }

    /** Returns the details of the user who sent the request (from the JWT). */
    @Transactional(readOnly = true)
    public UserResponse getCurrentUserProfile() {
        String userId = CurrentUserHelper.getCurrentUser().getUserId();
        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        return UserMapper.toUserResponse(user);
    }

    /** loginId may be an email (contains "@") or a user id like "emp-001" (any letter case). */
    private Optional<AppUser> findUserByLoginId(String loginId) {
        String cleanLoginId = loginId.trim();
        if (cleanLoginId.contains(EMAIL_SIGN)) {
            return appUserRepository.findByEmail(normalizeEmail(cleanLoginId));
        }
        return appUserRepository.findById(cleanLoginId.toUpperCase(Locale.ROOT));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
