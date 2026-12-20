package com.equipcare.org.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/** A role as React sees it. builtIn = one of the 7 roles that come with the system. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoleResponse {

    private String roleId;
    private String roleName;
    private String description;
    private String status;
    private List<String> permissions;
    private boolean builtIn;
}
