// The ONE axios instance used for every backend call.
// Pages never use axios directly: they call a service (authService, hospitalService ...),
// and the service uses this "api" object.
//
// What it does for every request:
//   1. Sends it to the gateway address from .env (VITE_API_BASE_URL).
//   2. Adds the header "Authorization: Bearer <token>" when the user is logged in.
//   3. Turns any error into a normal Error with a readable message:
//        error.message     -> text to show the user (the backend's "message")
//        error.status      -> HTTP status (0 when the server could not be reached)
//        error.fieldErrors -> { fieldName: 'problem' } for form fields (may be empty)
//   4. On 401 (not logged in / token expired) it logs the user out,
//      except for the login call itself (there 401 just means "wrong password").

import axios from 'axios';
import { getToken } from './tokenStorage';
import { API_PATHS, HTTP_STATUS } from '../constants/apiPaths';

const SERVER_UNREACHABLE_MESSAGE =
  'Cannot reach the EquipCare server. Please check that the backend is running and try again.';
const UNKNOWN_ERROR_MESSAGE = 'Something went wrong. Please try again.';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  headers: { 'Content-Type': 'application/json' },
});

// AuthContext gives us a function to call when the session has expired (see setUnauthorizedHandler).
let unauthorizedHandler = null;

export function setUnauthorizedHandler(handlerFunction) {
  unauthorizedHandler = handlerFunction;
}

// Step 2: add the token before every request.
function addTokenToRequest(config) {
  const token = getToken();
  if (token) {
    config.headers.Authorization = 'Bearer ' + token;
  }
  return config;
}

// Step 3: build a readable Error from an axios error.
function buildReadableError(axiosError) {
  // No response at all = the server is off or the network is down.
  if (!axiosError.response) {
    const error = new Error(SERVER_UNREACHABLE_MESSAGE);
    error.status = 0;
    error.fieldErrors = {};
    return error;
  }

  const responseBody = axiosError.response.data || {};
  const error = new Error(responseBody.message || UNKNOWN_ERROR_MESSAGE);
  error.status = axiosError.response.status;
  error.fieldErrors = responseBody.fieldErrors || {};
  return error;
}

function isLoginRequest(axiosError) {
  return axiosError.config && axiosError.config.url === API_PATHS.LOGIN;
}

// Step 4: handle errors coming back from the server.
function handleResponseError(axiosError) {
  const readableError = buildReadableError(axiosError);

  const isUnauthorized = readableError.status === HTTP_STATUS.UNAUTHORIZED;
  if (isUnauthorized && !isLoginRequest(axiosError) && unauthorizedHandler) {
    unauthorizedHandler();
  }

  return Promise.reject(readableError);
}

api.interceptors.request.use(addTokenToRequest);
api.interceptors.response.use((response) => response, handleResponseError);

export default api;
