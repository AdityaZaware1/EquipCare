package com.equipcare.org.repository;

import com.equipcare.org.entity.NotificationRead;
import com.equipcare.org.entity.NotificationReadId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

/** Database access for org.notification_read ("who has read what"). */
public interface NotificationReadRepository extends JpaRepository<NotificationRead, NotificationReadId> {

    /** Which of these notifications has this user already read? */
    List<NotificationRead> findByUserIdAndNotificationIdIn(String userId, Collection<String> notificationIds);
}
