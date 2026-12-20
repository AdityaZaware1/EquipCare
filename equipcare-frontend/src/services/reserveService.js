// Hospital emergency reserve rules (inventory-service /api/inventory/reserves).
// Each reserve comes back with a live check: currentCount, requiredMinimum, violated.

import api from './api';
import { API_PATHS } from '../constants/apiPaths';

// hospitalId is optional. For a hospital manager the server always uses their own hospital.
export async function getReserves(hospitalId) {
  const queryValues = {};
  if (hospitalId) {
    queryValues.hospitalId = hospitalId;
  }
  const response = await api.get(API_PATHS.RESERVES, { params: queryValues });
  return response.data;
}

// reserve = { hospitalId, categoryId, modelId (null = whole category), minimumQuantity,
//             reservePercentage, criticality, effectiveDate, status }
export async function createReserve(reserve) {
  const response = await api.post(API_PATHS.RESERVES, reserve);
  return response.data;
}

export async function updateReserve(reserveId, reserve) {
  const response = await api.put(API_PATHS.RESERVE_BY_ID(reserveId), reserve);
  return response.data;
}
