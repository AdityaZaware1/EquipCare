package com.equipcare.org.mapper;

import com.equipcare.org.dto.NotificationResponse;
import com.equipcare.org.entity.Notification;

/** Converts a Notification entity into the JSON object sent to React. */
public final class NotificationMapper {

    private NotificationMapper() {
    }

    /** "read" is passed in, because it depends on WHO is asking. */
    public static NotificationResponse toNotificationResponse(Notification notification, boolean read) {
        return NotificationResponse.builder()
                .notificationId(notification.getNotificationId())
                .severity(notification.getSeverity().name())
                .title(notification.getTitle())
                .message(notification.getMessage())
                .linkPath(notification.getLinkPath())
                .referenceId(notification.getReferenceId())
                .createdAt(notification.getCreatedAt())
                .read(read)
                .build();
    }
}
