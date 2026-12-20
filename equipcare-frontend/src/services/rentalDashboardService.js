// Numbers for the rental dashboards (rental-service /api/rental/dashboard).

import api from './api';
import { API_PATHS } from '../constants/apiPaths';

// External renter: { pendingRequests, approvedRequests, activeRentals (DISPATCHED + ACTIVE), cartCount,
//                    returnsInProgress, pendingExtensions, recentRequests }.
export async function getRenterSummary() {
  const response = await api.get(API_PATHS.RENTER_DASHBOARD_SUMMARY);
  return response.data;
}

// Hospital manager: { catalogItems, publishedItems, bookableItems, reservedItems, pendingRequests, awaitingDispatch,
//                    activeRentals, pendingExtensions, returnsToConfirm, returnsInChecks }.
export async function getHospitalRentalSummary() {
  const response = await api.get(API_PATHS.HOSPITAL_RENTAL_SUMMARY);
  return response.data;
}
