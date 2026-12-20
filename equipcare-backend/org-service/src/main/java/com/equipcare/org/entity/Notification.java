package com.equipcare.org.entity;

import com.equipcare.org.enums.NotificationSeverity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Table org.notification: one message for the bell.
 * Empty (null) target columns mean "for everyone".
 */
@Entity
@Table(name = "notification")
@Getter
@Setter
@NoArgsConstructor
public class Notification {

    @Id
    @Column(name = "notification_id")
    private String notificationId;

    /** Comma-separated role ids, for example "ROLE-ADMIN,ROLE-INV-MGR". Null = all roles. */
    @Column(name = "target_roles")
    private String targetRoles;

    @Column(name = "target_hospital_id")
    private String targetHospitalId;

    @Column(name = "target_user_id")
    private String targetUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false)
    private NotificationSeverity severity;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "message", nullable = false)
    private String message;

    /** React route to open when the notification is clicked, for example "/admin/hospitals". */
    @Column(name = "link_path")
    private String linkPath;

    @Column(name = "reference_id")
    private String referenceId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}
