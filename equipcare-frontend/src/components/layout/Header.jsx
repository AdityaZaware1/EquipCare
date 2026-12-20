import { useEffect, useState } from 'react';
import NotificationBell from './NotificationBell';
import ProfileMenu from './ProfileMenu';
import { useAuth } from '../../hooks/useAuth';
import * as hospitalService from '../../services/hospitalService';
import { getRoleLabel } from '../../constants/roles';

/**
 * The white bar at the top of every logged-in page.
 * Left: page title. Right: notification bell and the profile menu of the logged-in user.
 *
 * Props:
 *   pageTitle   -> big title on the left
 *   onMenuClick -> opens the sidebar on small screens
 */
function Header({ pageTitle, onMenuClick }) {
  const { user, logout } = useAuth();

  // The user's hospital (null for central staff such as the Group Admin).
  const [hospital, setHospital] = useState(null);

  useEffect(() => {
    if (!user.hospitalId) {
      return;
    }

    async function loadHospital() {
      try {
        const userHospital = await hospitalService.getHospitalById(user.hospitalId);
        setHospital(userHospital);
      } catch (error) {
        // Not critical: the header simply shows no hospital code.
        console.warn('Could not load the user hospital:', error.message);
      }
    }

    loadHospital();
  }, [user.hospitalId]);

  return (
    <header className="top-header">
      <div className="header-left">
        <button type="button" className="icon-btn mobile-only" aria-label="Open menu" onClick={onMenuClick}>
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
            <path d="M3 6h18M3 12h18M3 18h18" />
          </svg>
        </button>
        <h1 className="page-title">{pageTitle}</h1>
      </div>

      <div className="header-right">
        <NotificationBell />
        <ProfileMenu user={user} roleLabel={getRoleLabel(user.roleId)} hospital={hospital} onSignOut={logout} />
      </div>
    </header>
  );
}

export default Header;
