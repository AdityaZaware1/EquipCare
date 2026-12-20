package com.equipcare.org.dto;

import com.equipcare.org.enums.ActiveStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/** Body of POST and PUT /api/org/roles. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoleRequest {

    @NotBlank
    @Size(min = 2, max = 100)
    private String roleName;

    @Size(max = 500)
    private String description;

    /** Optional. A new role is ACTIVE when this is empty; an edit keeps the old status. */
    private ActiveStatus status;

    /** Optional list of permission names, for example ["MANAGE_HOSPITALS"]. */
    private List<String> permissions;
}
