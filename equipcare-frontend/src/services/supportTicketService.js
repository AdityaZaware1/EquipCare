// Logistics support tickets (logistics-service /api/logistics/support-tickets, docs/phase-7-api-contract.md section 4).
// Logistics and Group Admin see every ticket; an external renter gets only their own tickets (the server filters).
// No response ever contains an OTP, not even for OTP_ISSUE tickets.

import api from './api';
import { API_PATHS } from '../constants/apiPaths';
import { removeEmptyValues } from '../utils/queryParams';

// filters (optional) = { status, priority, category }
export async function getSupportTickets(filters = {}) {
  const response = await api.get(API_PATHS.SUPPORT_TICKETS, { params: removeEmptyValues(filters) });
  return response.data;
}

export async function getSupportTicketById(ticketId) {
  const response = await api.get(API_PATHS.SUPPORT_TICKET_BY_ID(ticketId));
  return response.data;
}

// Returns { open, inProgress, resolved, urgentOpen } (Logistics and Group Admin only).
export async function getSupportSummary() {
  const response = await api.get(API_PATHS.SUPPORT_TICKETS_SUMMARY);
  return response.data;
}

// ticketData = { deliveryId?, rentalId?, category, priority, subject, description }
export async function createSupportTicket(ticketData) {
  const response = await api.post(API_PATHS.SUPPORT_TICKETS, ticketData);
  return response.data;
}

// OPEN -> IN_PROGRESS, assigned to the logged-in logistics user.
export async function startSupportTicket(ticketId) {
  const response = await api.post(API_PATHS.SUPPORT_TICKET_START(ticketId), {});
  return response.data;
}

export async function resolveSupportTicket(ticketId, resolutionNotes) {
  const response = await api.post(API_PATHS.SUPPORT_TICKET_RESOLVE(ticketId), { resolutionNotes });
  return response.data;
}
