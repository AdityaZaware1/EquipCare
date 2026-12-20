// Hospital branches (org-service /api/org/hospitals).

import api from './api';
import { API_PATHS } from '../constants/apiPaths';

export async function getHospitals() {
  const response = await api.get(API_PATHS.HOSPITALS);
  return response.data;
}

export async function getHospitalById(hospitalId) {
  const response = await api.get(API_PATHS.HOSPITAL_BY_ID(hospitalId));
  return response.data;
}

// hospital = { hospitalName, hospitalCode, address, city, state, contactPhone, email, distanceFromCentralKm }
export async function createHospital(hospital) {
  const response = await api.post(API_PATHS.HOSPITALS, hospital);
  return response.data;
}

export async function updateHospital(hospitalId, hospital) {
  const response = await api.put(API_PATHS.HOSPITAL_BY_ID(hospitalId), hospital);
  return response.data;
}

// status = 'ACTIVE' or 'INACTIVE'
export async function setHospitalStatus(hospitalId, status) {
  const response = await api.patch(API_PATHS.HOSPITAL_STATUS(hospitalId), { status });
  return response.data;
}
