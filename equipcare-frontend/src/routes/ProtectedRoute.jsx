import { Navigate } from 'react-router-dom';
import { useAuth } from '../hooks/useAuth';
import { getRoleHomePath } from '../constants/roles';
import { ROUTE_PATHS } from '../constants/routePaths';

/**
 * Guards pages that need a login.
 *   - Not logged in            -> go to /signin
 *   - Logged in, wrong role    -> go to the user's own home page
 *   - Logged in, allowed role  -> show the page
 *
 * Usage:
 *   <ProtectedRoute allowedRoles={[ROLES.GROUP_ADMIN]}>
 *     <AppLayout roleId={ROLES.GROUP_ADMIN} />
 *   </ProtectedRoute>
 *
 * Props:
 *   allowedRoles -> list of role ids that may open the page (leave out = any logged-in user)
 *   children     -> the page to protect
 *
 * Note: this only hides pages. The real security check is on the backend (every endpoint checks the role).
 */
function ProtectedRoute({ allowedRoles, children }) {
  const { user, isLoggedIn } = useAuth();

  if (!isLoggedIn) {
    return <Navigate to={ROUTE_PATHS.SIGN_IN} replace />;
  }

  if (allowedRoles && !allowedRoles.includes(user.roleId)) {
    return <Navigate to={getRoleHomePath(user.roleId)} replace />;
  }

  return children;
}

export default ProtectedRoute;
