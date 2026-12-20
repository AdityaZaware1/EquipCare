// The logged-in user's notifications (org-service /api/org/notifications).

import api from './api';
import { API_PATHS } from '../constants/apiPaths';

export async function getMyNotifications() {
  const response = await api.get(API_PATHS.MY_NOTIFICATIONS);
  return response.data;
}

export async function markNotificationAsRead(notificationId) {
  await api.patch(API_PATHS.NOTIFICATION_READ(notificationId));
}

export async function markAllNotificationsAsRead() {
  await api.patch(API_PATHS.NOTIFICATIONS_READ_ALL);
}
