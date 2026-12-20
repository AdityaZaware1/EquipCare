package com.equipcare.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * The part of org-service's RoleResponse that auth-service needs
 * (answer of GET /api/org/roles/{roleId}). Extra JSON fields are ignored.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RoleSummary {

    private String roleId;
    private String roleName;
    private String status;
}
