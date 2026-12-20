// Logistics dashboard numbers: internal sharing transfers (inventory-service) and rental logistics (logistics-service).

import api from './api';
import { API_PATHS } from '../constants/apiPaths';

// Returns { pendingLogistics, pickupScheduled, inTransit, deliveredAwaitingReceipt, exceptions,
//           recentTransfers: [TransferResponse] (max 5) }
export async function getLogisticsSummary() {
  const response = await api.get(API_PATHS.LOGISTICS_DASHBOARD_SUMMARY);
  return response.data;
}

// Returns { pendingJobs, assignedJobs, activeDeliveries, awaitingOtp, completedToday, availableDrivers }
export async function getRentalLogisticsSummary() {
  const response = await api.get(API_PATHS.LOGISTICS_RENTAL_SUMMARY);
  return response.data;
}
