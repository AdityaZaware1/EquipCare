package com.equipcare.org.dto;

import com.equipcare.org.enums.NotificationSeverity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Body of POST /api/org/notifications (sent by other services).
 * Leave a target empty to mean "everyone" for that part.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationRequest {

    /** Role ids that should see it, for example ["ROLE-INV-MGR"]. Empty = all roles. */
    private List<String> targetRoles;

    private String targetHospitalId;

    private String targetUserId;

    @NotNull
    private NotificationSeverity severity;

    @NotBlank
    @Size(max = 150)
    private String title;

    @NotBlank
    @Size(max = 1000)
    private String message;

    @Size(max = 200)
    private String linkPath;

    @Size(max = 40)
    private String referenceId;
}
