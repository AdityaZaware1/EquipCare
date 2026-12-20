// Rental extensions (rental-service): the renter asks for a later end date, the owning hospital decides.
// See docs/phase-6-api-contract.md section 4.3.

import api from './api';
import { API_PATHS } from '../constants/apiPaths';

// All extension requests of one rental (newest first) -> ExtensionResponse[]
export async function getExtensions(rentalId) {
  const response = await api.get(API_PATHS.RENTAL_EXTENSIONS(rentalId));
  return response.data;
}

// extension = { newEndDate, reason }. The server calculates addedDays and addedCost.
export async function requestExtension(rentalId, extension) {
  const response = await api.post(API_PATHS.RENTAL_EXTENSIONS(rentalId), extension);
  return response.data;
}

// decision = { approve: boolean, notes } (notes required when rejecting). Hospital manager only.
export async function decideExtension(extensionId, decision) {
  const response = await api.post(API_PATHS.EXTENSION_DECISION(extensionId), decision);
  return response.data;
}

// The renter withdraws a PENDING extension request.
export async function cancelExtension(extensionId) {
  const response = await api.post(API_PATHS.EXTENSION_CANCEL(extensionId), {});
  return response.data;
}
