// Audit trail (org-service /api/org/audit-logs). Newest first.

import api from './api';
import { API_PATHS } from '../constants/apiPaths';

// filters = { action, entityType }. Empty filters are not sent.
export async function getAuditLogs(filters = {}) {
  const params = {};
  if (filters.action) {
    params.action = filters.action;
  }
  if (filters.entityType) {
    params.entityType = filters.entityType;
  }
  const response = await api.get(API_PATHS.AUDIT_LOGS, { params });
  return response.data;
}
