// Cleaning & sanitization (maintenance-service /api/maintenance/sanitization):
// requests, sanitizing an asset (issues a certificate), certificates, the queue and the dashboard.
// See docs/phase-4-api-contract.md section 3 "Sanitization".

import api from './api';
import { API_PATHS } from '../constants/apiPaths';
import { removeEmptyValues } from '../utils/queryParams';

// filters (optional) = { status }. A hospital manager only gets requests of their own hospital,
// an external renter only the requests they raised.
export async function getSanitizationRequests(filters = {}) {
  const response = await api.get(API_PATHS.SANITIZATION_REQUESTS, { params: removeEmptyValues(filters) });
  return response.data;
}

// request = { assetId, preferredDate, reason, notes, rentalId (renters: their active rental) } -> SanitizationRequestResponse
export async function createSanitizationRequest(request) {
  const response = await api.post(API_PATHS.SANITIZATION_REQUESTS, request);
  return response.data;
}

// sanitization = { requestId, protocol, condition, notes } (all optional) -> SanitizationRecordResponse (the certificate)
export async function sanitizeAsset(assetId, sanitization) {
  const response = await api.post(API_PATHS.SANITIZE_ASSET(assetId), sanitization);
  return response.data;
}

// filters (optional) = { assetId }. Newest first.
export async function getSanitizationCertificates(filters = {}) {
  const response = await api.get(API_PATHS.SANITIZATION_CERTIFICATES, { params: removeEmptyValues(filters) });
  return response.data;
}

// Returns { assetsPending: AssetResponse[], openRequests: SanitizationRequestResponse[] }
export async function getSanitizationQueue() {
  const response = await api.get(API_PATHS.SANITIZATION_QUEUE);
  return response.data;
}

// Returns { pendingRequests, assetsPending, certificatesThisMonth, recentCertificates: [max 5] }
export async function getSanitizationSummary() {
  const response = await api.get(API_PATHS.SANITIZATION_DASHBOARD_SUMMARY);
  return response.data;
}
