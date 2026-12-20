// Rental logistics jobs (logistics-service /api/logistics/jobs): rental deliveries and return pickups
// waiting for a driver. Jobs are created by rental-service; logistics only reads and assigns them.
// See docs/phase-6-api-contract.md section 3.

import api from './api';
import { API_PATHS } from '../constants/apiPaths';
import { removeEmptyValues } from '../utils/queryParams';

// filters (optional) = { status, type }. Newest first; an assigned job carries a "delivery" summary.
export async function getJobs(filters = {}) {
  const response = await api.get(API_PATHS.LOGISTICS_JOBS, { params: removeEmptyValues(filters) });
  return response.data;
}

export async function getJobById(jobId) {
  const response = await api.get(API_PATHS.LOGISTICS_JOB_BY_ID(jobId));
  return response.data;
}

// assignment = { personnelId, vehicleNumber (optional -> the driver's vehicle), expectedArrivalAt, notes }
// Returns the new DeliveryResponse (stage PACKED). The server sends the OTP to the receiver, never to us.
export async function assignJob(jobId, assignment) {
  const response = await api.post(API_PATHS.LOGISTICS_JOB_ASSIGN(jobId), assignment);
  return response.data;
}
