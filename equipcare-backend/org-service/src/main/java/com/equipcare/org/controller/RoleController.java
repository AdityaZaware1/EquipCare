package com.equipcare.org.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.org.dto.RoleRequest;
import com.equipcare.org.dto.RoleResponse;
import com.equipcare.org.service.RoleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Roles and permissions. Everyone logged in can read; only the Group Admin can change.
 */
@RestController
@RequestMapping("/api/org/roles")
public class RoleController {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @GetMapping
    @PreAuthorize(RoleConstants.IS_LOGGED_IN)
    public List<RoleResponse> listRoles() {
        return roleService.listRoles();
    }

    @GetMapping("/{roleId}")
    @PreAuthorize(RoleConstants.IS_LOGGED_IN)
    public RoleResponse getRole(@PathVariable String roleId) {
        return roleService.getRole(roleId);
    }

    @PostMapping
    @PreAuthorize(RoleConstants.IS_GROUP_ADMIN)
    @ResponseStatus(HttpStatus.CREATED)
    public RoleResponse createRole(@Valid @RequestBody RoleRequest request) {
        return roleService.createRole(request);
    }

    @PutMapping("/{roleId}")
    @PreAuthorize(RoleConstants.IS_GROUP_ADMIN)
    public RoleResponse updateRole(@PathVariable String roleId, @Valid @RequestBody RoleRequest request) {
        return roleService.updateRole(roleId, request);
    }
}
