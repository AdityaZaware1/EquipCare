// Delivery personnel (drivers) of the logistics team (logistics-service /api/logistics/personnel).

import api from './api';
import { API_PATHS } from '../constants/apiPaths';

// Returns PersonnelResponse[] = { personnelId, fullName, phone, vehicleNumber, vehicleType, status, currentJobId }
export async function getPersonnel() {
  const response = await api.get(API_PATHS.PERSONNEL);
  return response.data;
}

// person = { fullName, phone, vehicleNumber, vehicleType, status }
export async function createPersonnel(person) {
  const response = await api.post(API_PATHS.PERSONNEL, person);
  return response.data;
}

export async function updatePersonnel(personnelId, person) {
  const response = await api.put(API_PATHS.PERSONNEL_BY_ID(personnelId), person);
  return response.data;
}
