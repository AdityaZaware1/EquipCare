// Login, sign up and "who am I" calls (auth-service).

import api from './api';
import { API_PATHS } from '../constants/apiPaths';

// loginId can be an email or a user id (for example EMP-001).
// Returns { token, user }.
export async function login(loginId, password) {
  const response = await api.post(API_PATHS.LOGIN, { loginId, password });
  return response.data;
}

// External renter sign up. Returns the new user.
export async function register(signUpDetails) {
  const response = await api.post(API_PATHS.REGISTER, signUpDetails);
  return response.data;
}

// Returns the logged-in user (uses the saved token).
export async function getMe() {
  const response = await api.get(API_PATHS.ME);
  return response.data;
}
