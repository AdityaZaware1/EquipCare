// Rentals = approved requests (rental-service /api/rental/rentals).
// A RentalResponse also tells the caller what they may do (canExtend, canReturn, canRecall, computed by the server),
// and carries extensionCount, latestExtension and activeReturn (docs/phase-6-api-contract.md section 4.4).
// The actions themselves are in extensionService.js and returnService.js.

import api from './api';
import { API_PATHS } from '../constants/apiPaths';
import { removeEmptyValues } from '../utils/queryParams';

// filters (optional) = { status }. Renters get their own rentals, hospital managers those of their hospital.
export async function getRentals(filters = {}) {
  const response = await api.get(API_PATHS.RENTALS, { params: removeEmptyValues(filters) });
  return response.data;
}

export async function getRentalById(rentalId) {
  const response = await api.get(API_PATHS.RENTAL_BY_ID(rentalId));
  return response.data;
}

