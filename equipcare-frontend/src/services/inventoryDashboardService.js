// Inventory dashboard numbers (inventory-service /api/inventory/dashboard/summary).

import api from './api';
import { API_PATHS } from '../constants/apiPaths';

// hospitalId is optional (empty = whole organization).
// For a hospital manager the server always uses their own hospital.
export async function getInventorySummary(hospitalId) {
  const queryValues = {};
  if (hospitalId) {
    queryValues.hospitalId = hospitalId;
  }
  const response = await api.get(API_PATHS.INVENTORY_DASHBOARD_SUMMARY, { params: queryValues });
  return response.data;
}
