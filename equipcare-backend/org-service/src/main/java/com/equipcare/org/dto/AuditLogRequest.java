package com.equipcare.org.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Body of POST /api/org/audit-logs (sent by other services).
 * The actor is NOT in the body: it is taken from the JWT, so nobody can fake it.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogRequest {

    @NotBlank
    @Size(max = 60)
    private String action;

    @NotBlank
    @Size(max = 40)
    private String entityType;

    @Size(max = 40)
    private String entityId;

    @Size(max = 500)
    private String summary;

    @NotBlank
    @Size(max = 40)
    private String sourceService;
}
