package com.equipcare.auth.service;

import com.equipcare.auth.constants.AuthConstants;
import com.equipcare.auth.dto.CreateUserRequest;
import com.equipcare.auth.dto.UpdateUserRequest;
import com.equipcare.auth.dto.UserResponse;
import com.equipcare.auth.entity.AppUser;
import com.equipcare.auth.enums.AuditAction;
import com.equipcare.auth.enums.UserStatus;
import com.equipcare.auth.mapper.UserMapper;
import com.equipcare.auth.repository.AppUserRepository;
import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.common.security.CurrentUserHelper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Employee management for the Group Admin: list, create, edit, activate/deactivate.
 */
@Service
public class UserService {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final OrgValidationService orgValidationService;
    private final AuditLogSender auditLogSender;
    private final Clock clock;

    public UserService(AppUserRepository appUserRepository,
                       PasswordEncoder passwordEncoder,
                       OrgValidationService orgValidationService,
                       AuditLogSender auditLogSender,
                       Clock clock) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.orgValidationService = orgValidationService;
        this.auditLogSender = auditLogSender;
        this.clock = clock;
    }

    /** Staff only by default. includeRenters = true also returns the external renters. */
    @Transactional(readOnly = true)
    public List<UserResponse> listUsers(boolean includeRenters) {
        List<AppUser> users;
        if (includeRenters) {
            users = appUserRepository.findAllByOrderByUserIdAsc();
        } else {
            users = appUserRepository.findByRoleIdNotOrderByUserIdAsc(RoleConstants.EXTERNAL_RENTER);
        }

        List<UserResponse> userResponses = new ArrayList<>();
        for (AppUser user : users) {
            userResponses.add(UserMapper.toUserResponse(user));
        }
        return userResponses;
    }

    /** Creates a new employee with the next EMP-xxx id. */
    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        if (appUserRepository.existsByEmail(email)) {
            throw new BusinessException(AuthConstants.DUPLICATE_EMAIL_MESSAGE);
        }

        String hospitalId = emptyToNull(request.getHospitalId());
        orgValidationService.checkRoleCanBeAssigned(request.getRoleId());
        if (hospitalId != null) {
            orgValidationService.checkHospitalExists(hospitalId);
        }

        LocalDateTime now = LocalDateTime.now(clock);
        AppUser user = new AppUser();
        user.setUserId(String.format(AuthConstants.EMPLOYEE_ID_FORMAT, appUserRepository.getNextEmployeeNumber()));
        user.setFullName(request.getFullName().trim());
        user.setEmail(email);
        user.setPhoneNumber(emptyToNull(request.getPhoneNumber()));
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRoleId(request.getRoleId());
        user.setHospitalId(hospitalId);
        user.setStatus(UserStatus.ACTIVE);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        appUserRepository.save(user);

        auditLogSender.sendUserAudit(AuditAction.USER_CREATED, user.getUserId(),
                "Created employee " + user.getUserId() + " (" + user.getFullName() + ") with role " + user.getRoleId());
        return UserMapper.toUserResponse(user);
    }

    /** Changes name, phone, role and hospital. Email and password stay the same. */
    @Transactional
    public UserResponse updateUser(String userId, UpdateUserRequest request) {
        AppUser user = findUser(userId);
        String newHospitalId = emptyToNull(request.getHospitalId());

        // Only ask org-service when something really changed (fewer remote calls).
        boolean roleChanged = !request.getRoleId().equals(user.getRoleId());
        if (roleChanged) {
            orgValidationService.checkRoleCanBeAssigned(request.getRoleId());
        }
        boolean hospitalChanged = !Objects.equals(newHospitalId, user.getHospitalId());
        if (hospitalChanged && newHospitalId != null) {
            orgValidationService.checkHospitalExists(newHospitalId);
        }

        user.setFullName(request.getFullName().trim());
        user.setPhoneNumber(emptyToNull(request.getPhoneNumber()));
        user.setRoleId(request.getRoleId());
        user.setHospitalId(newHospitalId);
        user.setUpdatedAt(LocalDateTime.now(clock));
        appUserRepository.save(user);

        auditLogSender.sendUserAudit(AuditAction.USER_UPDATED, user.getUserId(),
                "Updated employee " + user.getUserId() + " (" + user.getFullName() + ")");
        return UserMapper.toUserResponse(user);
    }

    /** Activates or deactivates a user. An admin cannot deactivate their own account. */
    @Transactional
    public UserResponse updateUserStatus(String userId, UserStatus newStatus) {
        AppUser user = findUser(userId);

        String currentUserId = CurrentUserHelper.getCurrentUser().getUserId();
        boolean isOwnAccount = currentUserId.equals(user.getUserId());
        if (isOwnAccount && newStatus == UserStatus.INACTIVE) {
            throw new BusinessException(AuthConstants.CANNOT_DEACTIVATE_SELF_MESSAGE);
        }

        user.setStatus(newStatus);
        user.setUpdatedAt(LocalDateTime.now(clock));
        appUserRepository.save(user);

        auditLogSender.sendUserAudit(AuditAction.USER_STATUS_CHANGED, user.getUserId(),
                "Changed status of " + user.getUserId() + " to " + newStatus.name());
        return UserMapper.toUserResponse(user);
    }

    private AppUser findUser(String userId) {
        return appUserRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
    }

    /** React may send "" for an empty dropdown. We store that as NULL. */
    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
