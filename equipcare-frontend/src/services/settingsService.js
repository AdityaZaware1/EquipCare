// Platform policies / system settings (org-service /api/org/settings).

import api from './api';
import { API_PATHS } from '../constants/apiPaths';

export async function getSettings() {
  const response = await api.get(API_PATHS.SETTINGS);
  return response.data;
}

export async function updateSettings(settings) {
  const response = await api.put(API_PATHS.SETTINGS, settings);
  return response.data;
}
