package com.equipcare.org.service;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.common.exception.BusinessException;
import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.org.constants.OrgConstants;
import com.equipcare.org.dto.RoleRequest;
import com.equipcare.org.dto.RoleResponse;
import com.equipcare.org.entity.Role;
import com.equipcare.org.enums.ActiveStatus;
import com.equipcare.org.enums.AuditAction;
import com.equipcare.org.mapper.RoleMapper;
import com.equipcare.org.repository.RoleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Business rules for roles and their permissions.
 */
@Service
public class RoleService {

    private final RoleRepository roleRepository;
    private final AuditLogService auditLogService;
    private final Clock clock;

    public RoleService(RoleRepository roleRepository, AuditLogService auditLogService, Clock clock) {
        this.roleRepository = roleRepository;
        this.auditLogService = auditLogService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> listRoles() {
        List<RoleResponse> responses = new ArrayList<>();
        for (Role role : roleRepository.findAllByOrderByCreatedAtAscRoleIdAsc()) {
            responses.add(RoleMapper.toRoleResponse(role));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public RoleResponse getRole(String roleId) {
        return RoleMapper.toRoleResponse(findRole(roleId));
    }

    /** Creates a role with the next ROLE-xxx id (for example ROLE-008). */
    @Transactional
    public RoleResponse createRole(RoleRequest request) {
        String roleName = request.getRoleName().trim();
        if (roleRepository.existsByRoleNameIgnoreCase(roleName)) {
            throw new BusinessException(OrgConstants.DUPLICATE_ROLE_NAME_MESSAGE);
        }

        LocalDateTime now = LocalDateTime.now(clock);
        Role role = new Role();
        role.setRoleId(String.format(OrgConstants.ROLE_ID_FORMAT, roleRepository.getNextRoleNumber()));
        role.setRoleName(roleName);
        role.setDescription(request.getDescription());
        if (request.getStatus() == null) {
            role.setStatus(ActiveStatus.ACTIVE);
        } else {
            role.setStatus(request.getStatus());
        }
        role.setPermissions(cleanPermissionList(request.getPermissions()));
        role.setCreatedAt(now);
        role.setUpdatedAt(now);
        roleRepository.save(role);

        auditLogService.recordOwnAction(AuditAction.ROLE_CREATED, OrgConstants.ENTITY_ROLE,
                role.getRoleId(), "Created role " + roleName);
        return RoleMapper.toRoleResponse(role);
    }

    /** Edits a role. The 7 built-in roles can be edited, but never deactivated. */
    @Transactional
    public RoleResponse updateRole(String roleId, RoleRequest request) {
        Role role = findRole(roleId);

        String roleName = request.getRoleName().trim();
        if (roleRepository.existsByRoleNameIgnoreCaseAndRoleIdNot(roleName, roleId)) {
            throw new BusinessException(OrgConstants.DUPLICATE_ROLE_NAME_MESSAGE);
        }

        boolean isBuiltIn = RoleConstants.BUILT_IN_ROLES.contains(roleId);
        if (isBuiltIn && request.getStatus() == ActiveStatus.INACTIVE) {
            throw new BusinessException(OrgConstants.BUILT_IN_ROLE_INACTIVE_MESSAGE);
        }

        role.setRoleName(roleName);
        role.setDescription(request.getDescription());
        if (request.getStatus() != null) {
            role.setStatus(request.getStatus());
        }
        // Replace the old permission list with the new one.
        role.getPermissions().clear();
        role.getPermissions().addAll(cleanPermissionList(request.getPermissions()));
        role.setUpdatedAt(LocalDateTime.now(clock));
        roleRepository.save(role);

        auditLogService.recordOwnAction(AuditAction.ROLE_UPDATED, OrgConstants.ENTITY_ROLE,
                roleId, "Updated role " + roleName);
        return RoleMapper.toRoleResponse(role);
    }

    private Role findRole(String roleId) {
        return roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Role", roleId));
    }

    /** Removes empty values and duplicates (the database allows each permission only once per role). */
    private List<String> cleanPermissionList(List<String> permissions) {
        List<String> cleanList = new ArrayList<>();
        if (permissions == null) {
            return cleanList;
        }
        for (String permission : permissions) {
            if (permission == null || permission.isBlank()) {
                continue;
            }
            String trimmedPermission = permission.trim();
            if (!cleanList.contains(trimmedPermission)) {
                cleanList.add(trimmedPermission);
            }
        }
        return cleanList;
    }
}
