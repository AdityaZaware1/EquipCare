// Equipment requests from hospitals (inventory-service /api/inventory/requests).
// See docs/phase-3-api-contract.md section 4 "Equipment requests".

import api from './api';
import { API_PATHS } from '../constants/apiPaths';
import { removeEmptyValues } from '../utils/queryParams';

// filters (all optional) = { status, hospitalId, priority }. Newest request first.
// For a hospital manager the server always uses their own hospital.
export async function getRequests(filters = {}) {
  const response = await api.get(API_PATHS.REQUESTS, { params: removeEmptyValues(filters) });
  return response.data;
}

export async function getRequestById(requestId) {
  const response = await api.get(API_PATHS.REQUEST_BY_ID(requestId));
  return response.data;
}

// newRequest = { modelId, quantity, priority, purpose, requiredBy, specialSpecifications, notes }
// The hospital is taken from the login token, so it is not sent.
export async function createRequest(newRequest) {
  const response = await api.post(API_PATHS.REQUESTS, newRequest);
  return response.data;
}

export async function cancelRequest(requestId, reason) {
  const response = await api.post(API_PATHS.REQUEST_CANCEL(requestId), { reason });
  return response.data;
}

// Returns { requestId, remainingQuantity, totalEligible, sources: [ { sourceHospitalId, distanceKm,
//           safeMaxPick, reserveNote, assets: [AssetResponse] } ] }
export async function getEligibleStock(requestId) {
  const response = await api.get(API_PATHS.REQUEST_ELIGIBLE_STOCK(requestId));
  return response.data;
}

// decision = { decision: 'ALLOCATE' | 'REJECT' | 'AWAIT_AVAILABILITY', assetIds, expectedDeliveryDate, notes }
export async function decideRequest(requestId, decision) {
  const response = await api.post(API_PATHS.REQUEST_DECISION(requestId), decision);
  return response.data;
}
