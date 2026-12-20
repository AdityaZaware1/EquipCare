// Rental deliveries (logistics-service /api/logistics/deliveries): tracking stages, driver notes and the
// OTP handover. The OTP itself is never in any response (docs/phase-6-api-contract.md section 0.1).

import api from './api';
import { API_PATHS } from '../constants/apiPaths';
import { removeEmptyValues } from '../utils/queryParams';

// filters (optional) = { status: 'active' | 'completed' }
export async function getDeliveries(filters = {}) {
  const response = await api.get(API_PATHS.DELIVERIES, { params: removeEmptyValues(filters) });
  return response.data;
}

export async function getDeliveryById(deliveryId) {
  const response = await api.get(API_PATHS.DELIVERY_BY_ID(deliveryId));
  return response.data;
}

// Both legs of one rental (the delivery to the renter and, later, the return pickup).
export async function getDeliveriesByRental(rentalId) {
  const response = await api.get(API_PATHS.DELIVERIES_BY_RENTAL(rentalId));
  return response.data;
}

// Moves the delivery ONE stage forward. "stage" must be the next stage and never DELIVERED (the server answers 400).
export async function advanceStage(deliveryId, stage) {
  const response = await api.post(API_PATHS.DELIVERY_STAGE(deliveryId), { stage });
  return response.data;
}

export async function saveNotes(deliveryId, notes) {
  const response = await api.post(API_PATHS.DELIVERY_NOTES(deliveryId), { notes });
  return response.data;
}

// The driver types the OTP the receiver tells them. Correct -> stage DELIVERED; wrong -> 400 "Incorrect OTP (N attempts left)".
export async function verifyOtp(deliveryId, otp) {
  const response = await api.post(API_PATHS.DELIVERY_VERIFY_OTP(deliveryId), { otp });
  return response.data;
}

// Only the receiver may ask: a new OTP arrives in their notification bell. Returns { sentAt }.
export async function resendOtp(deliveryId) {
  const response = await api.post(API_PATHS.DELIVERY_RESEND_OTP(deliveryId), {});
  return response.data;
}
