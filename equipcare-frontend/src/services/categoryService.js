// Equipment categories (inventory-service /api/inventory/categories).

import api from './api';
import { API_PATHS } from '../constants/apiPaths';

export async function getCategories() {
  const response = await api.get(API_PATHS.CATEGORIES);
  return response.data;
}

// category = { categoryName, categoryCode, description, calibrationApplicable, maintenanceApplicable,
//              defaultMaintenanceIntervalDays, defaultCalibrationIntervalDays,
//              poolSplitFixedPct, poolSplitSharingPct, poolSplitRentalPct, status }
export async function createCategory(category) {
  const response = await api.post(API_PATHS.CATEGORIES, category);
  return response.data;
}

export async function updateCategory(categoryId, category) {
  const response = await api.put(API_PATHS.CATEGORY_BY_ID(categoryId), category);
  return response.data;
}
