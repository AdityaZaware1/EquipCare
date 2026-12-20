package com.equipcare.org.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Table org.notification_read: "user X has read notification Y".
 * A row exists only when the user has read it, so "read" is per user.
 */
@Entity
@Table(name = "notification_read")
@IdClass(NotificationReadId.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class NotificationRead {

    @Id
    @Column(name = "notification_id")
    private String notificationId;

    @Id
    @Column(name = "user_id")
    private String userId;

    @Column(name = "read_at", nullable = false)
    private LocalDateTime readAt;
}
