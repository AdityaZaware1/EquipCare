// Equipment readiness (inventory-service /api/inventory/readiness): which assets are blocked,
// due for maintenance / calibration / inspection / sanitization, or cleared. See docs/phase-4-api-contract.md section 1.

import api from './api';
import { API_PATHS } from '../constants/apiPaths';
import { removeEmptyValues } from '../utils/queryParams';

// filter = one of READINESS_FILTERS (constants/maintenance.js); '' = all non-retired assets. Returns AssetResponse[].
export async function getReadinessAssets(filter) {
  const response = await api.get(API_PATHS.READINESS, { params: removeEmptyValues({ filter }) });
  return response.data;
}

// Returns { blocked, maintenanceDue, calibrationOverdue, calibrationDueSoon, inspectionPending,
//           quarantined, sanitizationPending, cleared }
export async function getReadinessSummary() {
  const response = await api.get(API_PATHS.READINESS_SUMMARY);
  return response.data;
}
