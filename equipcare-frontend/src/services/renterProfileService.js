// The logged-in external renter's own profile (auth-service /api/auth/me/profile).

import api from './api';
import { API_PATHS } from '../constants/apiPaths';

// Returns { userId, fullName, email, phone, organizationName, organizationType, address, city }.
export async function getMyProfile() {
  const response = await api.get(API_PATHS.RENTER_PROFILE);
  return response.data;
}

// profile = { fullName, phone, organizationName, organizationType, address, city } (email cannot be changed).
export async function updateMyProfile(profile) {
  const response = await api.put(API_PATHS.RENTER_PROFILE, profile);
  return response.data;
}
