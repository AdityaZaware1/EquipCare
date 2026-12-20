// Biomedical work on assets (maintenance-service /api/maintenance): record outcomes, read records,
// maintenance tickets and the maintenance dashboard. See docs/phase-4-api-contract.md section 3.

import api from './api';
import { API_PATHS } from '../constants/apiPaths';
import { removeEmptyValues } from '../utils/queryParams';

// ---------- Recording outcomes (Maintenance Team) ----------

// maintenance = { maintenanceType, outcomeStatus, cost, notes, ticketId (optional) } -> MaintenanceRecordResponse
export async function recordMaintenance(assetId, maintenance) {
  const response = await api.post(API_PATHS.ASSET_MAINTENANCE(assetId), maintenance);
  return response.data;
}

// calibration = { resultStatus, certificateNo (needed for VALID / DUE_SOON), notes } -> CalibrationRecordResponse
export async function recordCalibration(assetId, calibration) {
  const response = await api.post(API_PATHS.ASSET_CALIBRATION(assetId), calibration);
  return response.data;
}

// inspection = { result, checklistScore (0-100), notes } -> InspectionRecordResponse
export async function recordInspection(assetId, inspection) {
  const response = await api.post(API_PATHS.ASSET_INSPECTION(assetId), inspection);
  return response.data;
}

// ---------- Records (newest first). filters (optional) = { assetId } ----------

export async function getMaintenanceRecords(filters = {}) {
  const response = await api.get(API_PATHS.MAINTENANCE_RECORDS, { params: removeEmptyValues(filters) });
  return response.data;
}

export async function getCalibrationRecords(filters = {}) {
  const response = await api.get(API_PATHS.CALIBRATION_RECORDS, { params: removeEmptyValues(filters) });
  return response.data;
}

export async function getInspectionRecords(filters = {}) {
  const response = await api.get(API_PATHS.INSPECTION_RECORDS, { params: removeEmptyValues(filters) });
  return response.data;
}

// ---------- Maintenance tickets ----------

// filters (optional) = { status, assetId }. A hospital manager only gets tickets of their own hospital,
// an external renter only the tickets they raised.
export async function getTickets(filters = {}) {
  const response = await api.get(API_PATHS.TICKETS, { params: removeEmptyValues(filters) });
  return response.data;
}

// ticket = { assetId, issue, description, expectedDate, contactPhone, rentalId (renters: their active rental) } -> TicketResponse
export async function createTicket(ticket) {
  const response = await api.post(API_PATHS.TICKETS, ticket);
  return response.data;
}

// Assigns the logged-in technician; the ticket becomes IN_PROGRESS.
export async function assignTicket(ticketId) {
  const response = await api.post(API_PATHS.TICKET_ASSIGN(ticketId), {});
  return response.data;
}

// certification = { certifiedCondition: 'EXCELLENT' | 'GOOD' | 'NEEDS_REPAIR', notes } -> TicketResponse (COMPLETED)
export async function certifyTicket(ticketId, certification) {
  const response = await api.post(API_PATHS.TICKET_CERTIFY(ticketId), certification);
  return response.data;
}

// The person who raised a COMPLETED ticket rates the service. feedback = { rating (1-5), feedback } -> TicketResponse
export async function submitTicketFeedback(ticketId, feedback) {
  const response = await api.post(API_PATHS.TICKET_FEEDBACK(ticketId), feedback);
  return response.data;
}

// ---------- Dashboard ----------

// Returns { openTickets, inProgressTickets, completedThisMonth, recordsThisMonth, readiness: { ...readiness summary } }
export async function getMaintenanceSummary() {
  const response = await api.get(API_PATHS.MAINTENANCE_DASHBOARD_SUMMARY);
  return response.data;
}
