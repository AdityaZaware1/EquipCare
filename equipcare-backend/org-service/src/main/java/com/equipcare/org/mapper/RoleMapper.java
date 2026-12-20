package com.equipcare.org.mapper;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.org.dto.RoleResponse;
import com.equipcare.org.entity.Role;

import java.util.ArrayList;

/** Converts a Role entity into the JSON object sent to React. */
public final class RoleMapper {

    private RoleMapper() {
    }

    public static RoleResponse toRoleResponse(Role role) {
        boolean builtIn = RoleConstants.BUILT_IN_ROLES.contains(role.getRoleId());

        return RoleResponse.builder()
                .roleId(role.getRoleId())
                .roleName(role.getRoleName())
                .description(role.getDescription())
                .status(role.getStatus().name())
                .permissions(new ArrayList<>(role.getPermissions()))
                .builtIn(builtIn)
                .build();
    }
}
