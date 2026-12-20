package com.equipcare.org.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Table org.audit_log: one "who did what, when" entry. Rows are never changed. */
@Entity
@Table(name = "audit_log")
@Getter
@Setter
@NoArgsConstructor
public class AuditLog {

    @Id
    @Column(name = "audit_id")
    private String auditId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "actor_id", nullable = false)
    private String actorId;

    @Column(name = "actor_role", nullable = false)
    private String actorRole;

    /** For example HOSPITAL_CREATED or USER_STATUS_CHANGED. */
    @Column(name = "action", nullable = false)
    private String action;

    /** For example "hospital" or "user". */
    @Column(name = "entity_type", nullable = false)
    private String entityType;

    @Column(name = "entity_id")
    private String entityId;

    @Column(name = "summary")
    private String summary;

    /** Which microservice wrote it, for example "auth-service". */
    @Column(name = "source_service", nullable = false)
    private String sourceService;
}
