package com.equipcare.org.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.Objects;

/**
 * The primary key of notification_read has TWO columns (notification_id + user_id).
 * JPA needs a small class like this to represent such a key.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class NotificationReadId implements Serializable {

    private String notificationId;
    private String userId;

    // JPA compares keys with equals/hashCode, so both must use the two key fields.
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof NotificationReadId)) {
            return false;
        }
        NotificationReadId otherId = (NotificationReadId) other;
        return Objects.equals(notificationId, otherId.notificationId) && Objects.equals(userId, otherId.userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(notificationId, userId);
    }
}
