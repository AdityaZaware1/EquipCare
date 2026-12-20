// Rental requests from external renters (rental-service /api/rental/requests).
// See docs/phase-5-api-contract.md section 5 "Rental requests".

import api from './api';
import { API_PATHS } from '../constants/apiPaths';
import { removeEmptyValues } from '../utils/queryParams';

// filters (optional) = { status }. Newest first.
// A renter gets only their own requests; a hospital manager only those for their hospital.
export async function getRentalRequests(filters = {}) {
  const response = await api.get(API_PATHS.RENTAL_REQUESTS, { params: removeEmptyValues(filters) });
  return response.data;
}

export async function getRentalRequestById(requestId) {
  const response = await api.get(API_PATHS.RENTAL_REQUEST_BY_ID(requestId));
  return response.data;
}

// newRequest = { catalogItemId, startDate, endDate, facilityName, deliveryAddress, notes }
// The server calculates the duration and the cost, and reserves the device.
export async function createRentalRequest(newRequest) {
  const response = await api.post(API_PATHS.RENTAL_REQUESTS, newRequest);
  return response.data;
}

// reason is optional (null is fine).
export async function cancelRentalRequest(requestId, reason) {
  const response = await api.post(API_PATHS.RENTAL_REQUEST_CANCEL(requestId), { reason });
  return response.data;
}

// decision = { approve: true | false, notes } (notes are required when rejecting).
export async function decideRentalRequest(requestId, decision) {
  const response = await api.post(API_PATHS.RENTAL_REQUEST_DECISION(requestId), decision);
  return response.data;
}
