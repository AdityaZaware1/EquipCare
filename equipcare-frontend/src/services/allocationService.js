// Allocations = assets reserved for a request (inventory-service /api/inventory/allocations).

import api from './api';
import { API_PATHS } from '../constants/apiPaths';
import { removeEmptyValues } from '../utils/queryParams';

// status is optional (empty = all allocations).
export async function getAllocations(status) {
  const response = await api.get(API_PATHS.ALLOCATIONS, { params: removeEmptyValues({ status }) });
  return response.data;
}

// Only possible before the transfer is dispatched (the server checks this).
export async function cancelAllocation(allocationId, reason) {
  const response = await api.post(API_PATHS.ALLOCATION_CANCEL(allocationId), { reason });
  return response.data;
}
