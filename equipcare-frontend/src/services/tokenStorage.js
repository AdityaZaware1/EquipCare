// Saves, reads and removes the login token (JWT) in the browser's localStorage.
// Only this file touches localStorage for the token.

import { TOKEN_STORAGE_KEY } from '../constants/storageKeys';

export function getToken() {
  return localStorage.getItem(TOKEN_STORAGE_KEY);
}

export function saveToken(token) {
  localStorage.setItem(TOKEN_STORAGE_KEY, token);
}

export function removeToken() {
  localStorage.removeItem(TOKEN_STORAGE_KEY);
}
