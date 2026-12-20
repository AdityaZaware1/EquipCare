// Equipment models (inventory-service /api/inventory/models).

import api from './api';
import { API_PATHS } from '../constants/apiPaths';

// categoryId is optional: without it, all models are returned.
export async function getModels(categoryId) {
  const queryValues = {};
  if (categoryId) {
    queryValues.categoryId = categoryId;
  }
  const response = await api.get(API_PATHS.MODELS, { params: queryValues });
  return response.data;
}

// model = { categoryId, equipmentName, manufacturer, modelNumber, description, specifications,
//           defaultLifespanYears, defaultMaintenanceIntervalDays, defaultCalibrationIntervalDays, status }
export async function createModel(model) {
  const response = await api.post(API_PATHS.MODELS, model);
  return response.data;
}

export async function updateModel(modelId, model) {
  const response = await api.put(API_PATHS.MODEL_BY_ID(modelId), model);
  return response.data;
}
