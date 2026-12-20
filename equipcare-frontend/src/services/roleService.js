// Roles and permissions (org-service /api/org/roles).

import api from './api';
import { API_PATHS } from '../constants/apiPaths';

export async function getRoles() {
  const response = await api.get(API_PATHS.ROLES);
  return response.data;
}

// role = { roleName, description, status, permissions: [...] }
export async function createRole(role) {
  const response = await api.post(API_PATHS.ROLES, role);
  return response.data;
}

export async function updateRole(roleId, role) {
  const response = await api.put(API_PATHS.ROLE_BY_ID(roleId), role);
  return response.data;
}
