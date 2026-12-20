import { useAuth } from '../../hooks/useAuth';
import { getRoleLabel } from '../../constants/roles';
import './AuthPages.css';

/**
 * Shown when a logged-in user's role has no portal in the app
 * (for example a new custom role created by the Group Admin, like ROLE-008).
 */
function NoPortalPage() {
  const { user, logout } = useAuth();

  return (
    <main className="auth-view">
      <div className="card">
        <div className="card-header">
          <h2 className="card-title">No portal for your role yet</h2>
        </div>
        <div className="card-body form-stack">
          <p className="muted-text">
            Hello {user.fullName}. Your role <strong>{getRoleLabel(user.roleId)}</strong> does not have its own pages yet.
            Please contact the Group Admin to get a role with a portal.
          </p>
          <button type="button" className="btn btn-danger btn-sm" onClick={logout}>
            Sign Out
          </button>
        </div>
      </div>
    </main>
  );
}

export default NoPortalPage;
