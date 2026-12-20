package com.equipcare.org.service;

import com.equipcare.common.exception.ResourceNotFoundException;
import com.equipcare.common.security.AuthenticatedUser;
import com.equipcare.common.security.CurrentUserHelper;
import com.equipcare.org.constants.OrgConstants;
import com.equipcare.org.dto.NotificationRequest;
import com.equipcare.org.dto.NotificationResponse;
import com.equipcare.org.entity.Notification;
import com.equipcare.org.entity.NotificationRead;
import com.equipcare.org.entity.NotificationReadId;
import com.equipcare.org.mapper.NotificationMapper;
import com.equipcare.org.repository.NotificationReadRepository;
import com.equipcare.org.repository.NotificationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Notifications for the bell. "Read" is saved PER USER in notification_read.
 */
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationReadRepository notificationReadRepository;
    private final Clock clock;
    private final int maxResults;

    public NotificationService(NotificationRepository notificationRepository,
                               NotificationReadRepository notificationReadRepository,
                               Clock clock,
                               @Value("${app.notification.max-results}") int maxResults) {
        this.notificationRepository = notificationRepository;
        this.notificationReadRepository = notificationReadRepository;
        this.clock = clock;
        this.maxResults = maxResults;
    }

    /** The newest notifications for the logged-in user, each with its own read flag. */
    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyNotifications() {
        AuthenticatedUser currentUser = CurrentUserHelper.getCurrentUser();
        List<Notification> notifications = findVisibleNotifications(currentUser);
        Set<String> readIds = findReadNotificationIds(currentUser.getUserId(), notifications);

        List<NotificationResponse> responses = new ArrayList<>();
        for (Notification notification : notifications) {
            boolean read = readIds.contains(notification.getNotificationId());
            responses.add(NotificationMapper.toNotificationResponse(notification, read));
        }
        return responses;
    }

    /** Marks one notification as read for the current user (doing it twice is fine). */
    @Transactional
    public void markAsRead(String notificationId) {
        if (!notificationRepository.existsById(notificationId)) {
            throw new ResourceNotFoundException("Notification", notificationId);
        }
        String userId = CurrentUserHelper.getCurrentUser().getUserId();
        saveReadIfMissing(notificationId, userId);
    }

    /** Marks every notification the user can see in the bell as read. */
    @Transactional
    public void markAllAsRead() {
        AuthenticatedUser currentUser = CurrentUserHelper.getCurrentUser();
        for (Notification notification : findVisibleNotifications(currentUser)) {
            saveReadIfMissing(notification.getNotificationId(), currentUser.getUserId());
        }
    }

    /** Creates a notification (used by other services). Empty targets mean "everyone". */
    @Transactional
    public NotificationResponse createNotification(NotificationRequest request) {
        Notification notification = new Notification();
        notification.setNotificationId(
                String.format(OrgConstants.NOTIFICATION_ID_FORMAT, notificationRepository.getNextNotificationNumber()));
        notification.setTargetRoles(joinRoles(request.getTargetRoles()));
        notification.setTargetHospitalId(emptyToNull(request.getTargetHospitalId()));
        notification.setTargetUserId(emptyToNull(request.getTargetUserId()));
        notification.setSeverity(request.getSeverity());
        notification.setTitle(request.getTitle());
        notification.setMessage(request.getMessage());
        notification.setLinkPath(emptyToNull(request.getLinkPath()));
        notification.setReferenceId(emptyToNull(request.getReferenceId()));
        notification.setCreatedAt(LocalDateTime.now(clock));
        notificationRepository.save(notification);

        return NotificationMapper.toNotificationResponse(notification, false);
    }

    private List<Notification> findVisibleNotifications(AuthenticatedUser user) {
        return notificationRepository.findVisibleToUser(
                user.getRoleId(), user.getHospitalId(), user.getUserId(), maxResults);
    }

    /** Returns the ids (out of the given list) that this user has already read. */
    private Set<String> findReadNotificationIds(String userId, List<Notification> notifications) {
        List<String> notificationIds = new ArrayList<>();
        for (Notification notification : notifications) {
            notificationIds.add(notification.getNotificationId());
        }

        Set<String> readIds = new HashSet<>();
        List<NotificationRead> readRows =
                notificationReadRepository.findByUserIdAndNotificationIdIn(userId, notificationIds);
        for (NotificationRead readRow : readRows) {
            readIds.add(readRow.getNotificationId());
        }
        return readIds;
    }

    private void saveReadIfMissing(String notificationId, String userId) {
        NotificationReadId readId = new NotificationReadId(notificationId, userId);
        if (!notificationReadRepository.existsById(readId)) {
            notificationReadRepository.save(new NotificationRead(notificationId, userId, LocalDateTime.now(clock)));
        }
    }

    /** ["ROLE-ADMIN", "ROLE-INV-MGR"] becomes "ROLE-ADMIN,ROLE-INV-MGR". Empty list becomes null (= all roles). */
    private String joinRoles(List<String> roles) {
        List<String> cleanRoles = new ArrayList<>();
        if (roles != null) {
            for (String role : roles) {
                if (role != null && !role.isBlank()) {
                    cleanRoles.add(role.trim());
                }
            }
        }
        if (cleanRoles.isEmpty()) {
            return null;
        }
        return String.join(OrgConstants.ROLE_LIST_SEPARATOR, cleanRoles);
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
