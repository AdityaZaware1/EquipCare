import { useContext } from 'react';
import { AuthContext } from '../context/contextObjects';

// Gives you { user, token, isLoggedIn, login, logout } from AuthContext.
// Usage: const { user, logout } = useAuth();
export function useAuth() {
  return useContext(AuthContext);
}
