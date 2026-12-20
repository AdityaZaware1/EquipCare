import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import * as authService from '../services/authService';
import { getToken, saveToken, removeToken } from '../services/tokenStorage';
import { setUnauthorizedHandler } from '../services/api';
import { ROUTE_PATHS } from '../constants/routePaths';
import Loader from '../components/common/Loader';
import { AuthContext } from './contextObjects';

/**
 * Keeps track of who is logged in, for the whole app.
 *
 * Gives every component:
 *   user       -> the logged-in user (UserResponse from the API) or null
 *   token      -> the JWT or null
 *   isLoggedIn -> true / false
 *   login(loginId, password) -> calls the API, saves the token, sets the user
 *   logout()   -> forgets the token and goes to the Sign In page
 *
 * When the app starts and a token is already saved, we call GET /api/auth/me
 * to get the user again (so a page refresh does not log you out).
 */
export function AuthProvider({ children }) {
  const navigate = useNavigate();

  const [user, setUser] = useState(null);
  const [token, setToken] = useState(getToken());
  const [isRestoringSession, setIsRestoringSession] = useState(getToken() !== null);

  function clearSession() {
    removeToken();
    setToken(null);
    setUser(null);
  }

  function logout() {
    clearSession();
    navigate(ROUTE_PATHS.SIGN_IN, { replace: true });
  }

  async function login(loginId, password) {
    const loginResult = await authService.login(loginId, password);
    saveToken(loginResult.token);
    setToken(loginResult.token);
    setUser(loginResult.user);
    return loginResult.user;
  }

  // When any API call answers 401 (token expired or invalid), log out.
  useEffect(() => {
    setUnauthorizedHandler(() => {
      clearSession();
      navigate(ROUTE_PATHS.SIGN_IN, { replace: true });
    });
    return () => setUnauthorizedHandler(null);
  }, [navigate]);

  // On app start: if a token was saved earlier, load the user it belongs to.
  useEffect(() => {
    if (!getToken()) {
      return;
    }

    async function restoreSession() {
      try {
        const currentUser = await authService.getMe();
        setUser(currentUser);
      } catch (error) {
        // The token is no longer valid, or the server is down: start logged out.
        console.warn('Could not restore the session:', error.message);
        clearSession();
      } finally {
        setIsRestoringSession(false);
      }
    }

    restoreSession();
  }, []);

  if (isRestoringSession) {
    return <Loader text="Restoring your session..." fullPage />;
  }

  const authValue = {
    user,
    token,
    isLoggedIn: user !== null,
    login,
    logout,
  };

  return <AuthContext.Provider value={authValue}>{children}</AuthContext.Provider>;
}
