// Employee management for the Group Admin (auth-service /api/auth/users).

import api from './api';
import { API_PATHS } from '../constants/apiPaths';

// Staff users only. Pass true to also get external renters.
export async function getUsers(includeRenters = false) {
  const response = await api.get(API_PATHS.USERS, { params: { includeRenters } });
  return response.data;
}

// newUser = { fullName, email, phoneNumber, roleId, hospitalId, password }
export async function createUser(newUser) {
  const response = await api.post(API_PATHS.USERS, newUser);
  return response.data;
}

// changes = { fullName, phoneNumber, roleId, hospitalId }
export async function updateUser(userId, changes) {
  const response = await api.put(API_PATHS.USER_BY_ID(userId), changes);
  return response.data;
}

// status = 'ACTIVE' or 'INACTIVE'
export async function setUserStatus(userId, status) {
  const response = await api.patch(API_PATHS.USER_STATUS(userId), { status });
  return response.data;
}
