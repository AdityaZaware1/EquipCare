// Returns and recalls of rented equipment (rental-service). See docs/phase-6-api-contract.md section 4.4.

import api from './api';
import { API_PATHS } from '../constants/apiPaths';
import { removeEmptyValues } from '../utils/queryParams';

// Renter: ask for a return pickup. returnRequest = { preferredDate, pickupAddress, reason } -> ReturnResponse
export async function requestReturn(rentalId, returnRequest) {
  const response = await api.post(API_PATHS.RENTAL_RETURN(rentalId), returnRequest);
  return response.data;
}

// Hospital manager: recall an active rental. recall = { reason, urgency, notes } -> RecallResponse
export async function recallRental(rentalId, recall) {
  const response = await api.post(API_PATHS.RENTAL_RECALL(rentalId), recall);
  return response.data;
}

// filters (optional) = { status }. Renters get their own returns, hospital managers those of their hospital.
export async function getReturns(filters = {}) {
  const response = await api.get(API_PATHS.RETURNS, { params: removeEmptyValues(filters) });
  return response.data;
}

export async function getRecalls() {
  const response = await api.get(API_PATHS.RECALLS);
  return response.data;
}

// Hospital manager: the unit has arrived. receipt = { condition, notes }.
// The server sends the unit to maintenance and sanitization (return status PENDING_CHECKS).
export async function confirmReceipt(returnId, receipt) {
  const response = await api.post(API_PATHS.RETURN_CONFIRM_RECEIPT(returnId), receipt);
  return response.data;
}

// Manual fallback: finish the return when the asset is ready again (400 with the reasons otherwise).
export async function completeReturn(returnId) {
  const response = await api.post(API_PATHS.RETURN_COMPLETE(returnId), {});
  return response.data;
}
