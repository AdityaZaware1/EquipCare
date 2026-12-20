package com.equipcare.org.repository;

import com.equipcare.org.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/** Database access for org.notification. */
public interface NotificationRepository extends JpaRepository<Notification, String> {

    /**
     * The newest notifications meant for one user. A notification matches when ALL of these are true:
     *   - target_roles is empty, or contains the user's role
     *     (we add commas around both sides so "ROLE-ADMIN" does not match "ROLE-ADMIN-2"),
     *   - target_hospital_id is empty, or is the user's hospital,
     *   - target_user_id is empty, or is the user.
     */
    @Query(value = """
            SELECT * FROM org.notification n
            WHERE (n.target_roles IS NULL
                   OR (',' || n.target_roles || ',') LIKE ('%,' || :roleId || ',%'))
              AND (n.target_hospital_id IS NULL OR n.target_hospital_id = :hospitalId)
              AND (n.target_user_id IS NULL OR n.target_user_id = :userId)
            ORDER BY n.created_at DESC, n.notification_id DESC
            LIMIT :maxResults
            """, nativeQuery = true)
    List<Notification> findVisibleToUser(@Param("roleId") String roleId,
                                         @Param("hospitalId") String hospitalId,
                                         @Param("userId") String userId,
                                         @Param("maxResults") int maxResults);

    @Query(value = "SELECT nextval('org.notification_id_seq')", nativeQuery = true)
    long getNextNotificationNumber();
}
