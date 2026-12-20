import { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import * as notificationService from '../../services/notificationService';
import { useClickOutside } from '../../hooks/useClickOutside';
import { useToast } from '../../hooks/useToast';
import { TOAST_TYPES, NOTIFICATION_POPOVER_LIMIT } from '../../constants/uiSettings';

/**
 * The bell icon in the header, with a red number for unread notifications.
 * Clicking it opens a list. Clicking a notification marks it as read
 * and opens its page (linkPath) if it has one.
 */
function NotificationBell() {
  const navigate = useNavigate();
  const { showToast } = useToast();
  const wrapperRef = useRef(null);

  const [notificationList, setNotificationList] = useState([]);
  const [isOpen, setIsOpen] = useState(false);
  const [loadError, setLoadError] = useState('');

  useClickOutside(wrapperRef, closePopover);

  useEffect(() => {
    loadNotifications();
  }, []);

  function closePopover() {
    setIsOpen(false);
  }

  async function loadNotifications() {
    try {
      setLoadError('');
      const notifications = await notificationService.getMyNotifications();
      setNotificationList(notifications);
    } catch (error) {
      setLoadError(error.message);
    }
  }

  function togglePopover() {
    // Refresh the list every time the popover is opened.
    if (!isOpen) {
      loadNotifications();
    }
    setIsOpen(!isOpen);
  }

  // Marks one notification as read in our local list (no new API call needed).
  function setReadLocally(notificationId) {
    setNotificationList((currentList) =>
      currentList.map((notification) => {
        if (notification.notificationId === notificationId) {
          return { ...notification, read: true };
        }
        return notification;
      }),
    );
  }

  async function handleNotificationClick(notification) {
    try {
      if (!notification.read) {
        await notificationService.markNotificationAsRead(notification.notificationId);
        setReadLocally(notification.notificationId);
      }
      if (notification.linkPath) {
        setIsOpen(false);
        navigate(notification.linkPath);
      }
    } catch (error) {
      showToast(error.message, TOAST_TYPES.ERROR);
    }
  }

  async function handleMarkAllRead() {
    try {
      await notificationService.markAllNotificationsAsRead();
      setNotificationList((currentList) => currentList.map((notification) => ({ ...notification, read: true })));
    } catch (error) {
      showToast(error.message, TOAST_TYPES.ERROR);
    }
  }

  const unreadCount = notificationList.filter((notification) => !notification.read).length;
  const visibleNotifications = notificationList.slice(0, NOTIFICATION_POPOVER_LIMIT);

  return (
    <div className="notification-wrap" ref={wrapperRef}>
      <button type="button" className="icon-btn notification-btn" aria-label="Notifications" onClick={togglePopover}>
        <svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
          <path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9" />
          <path d="M13.73 21a2 2 0 0 1-3.46 0" />
        </svg>
        {unreadCount > 0 && <span className="badge-count">{unreadCount}</span>}
      </button>

      {isOpen && (
        <div className="notifications-popover" role="dialog" aria-label="Notifications">
          <div className="popover-header">
            <strong>Notifications</strong>
            <button type="button" className="btn-link" onClick={handleMarkAllRead} disabled={unreadCount === 0}>
              Mark all read
            </button>
          </div>

          <div className="notifications-list">
            {loadError && <div className="empty-state small-text text-danger">{loadError}</div>}

            {!loadError && visibleNotifications.length === 0 && <div className="empty-state small-text">No notifications.</div>}

            {visibleNotifications.map((notification) => (
              <div
                key={notification.notificationId}
                className={notification.read ? 'notif-item' : 'notif-item unread'}
                onClick={() => handleNotificationClick(notification)}
              >
                <div className="notif-title">{notification.title}</div>
                <div className="notif-msg">{notification.message}</div>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}

export default NotificationBell;
