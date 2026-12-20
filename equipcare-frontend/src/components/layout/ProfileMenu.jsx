import { useRef, useState } from 'react';
import { useClickOutside } from '../../hooks/useClickOutside';
import { formatPhone, getInitial } from '../../utils/format';

/**
 * The round "profile chip" on the right of the header.
 * Clicking it opens a small menu with the user's email, phone, branch and a Sign Out button.
 *
 * Props:
 *   user        -> the logged-in user
 *   roleLabel   -> friendly role name, for example "Group Admin"
 *   hospital    -> the user's hospital (or null for central staff)
 *   onSignOut   -> called when "Sign Out" is clicked
 */
function ProfileMenu({ user, roleLabel, hospital, onSignOut }) {
  const wrapperRef = useRef(null);
  const [isOpen, setIsOpen] = useState(false);

  useClickOutside(wrapperRef, closeMenu);

  function closeMenu() {
    setIsOpen(false);
  }

  // Small text under the name: "Hospital Manager • MCGH", or just the role for central staff.
  let subtitle = roleLabel;
  if (hospital) {
    subtitle = roleLabel + ' • ' + hospital.hospitalCode;
  }

  let branchText = 'Central Organization';
  if (hospital) {
    branchText = 'Branch: ' + hospital.hospitalName;
  }

  return (
    <div className="profile-wrap" ref={wrapperRef}>
      <button type="button" className="profile-chip" onClick={() => setIsOpen(!isOpen)}>
        <div className="profile-avatar header-avatar-initial">{getInitial(user.fullName)}</div>
        <div className="profile-meta">
          <span className="profile-name">{user.fullName}</span>
          <span className="profile-sub">{subtitle}</span>
        </div>
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
          <path d="M6 9l6 6 6-6" />
        </svg>
      </button>

      {isOpen && (
        <div className="profile-menu" role="menu">
          <div className="profile-menu-header">
            <div className="muted-text small-text">{user.email}</div>
            {user.phoneNumber && <div className="muted-text small-text">{formatPhone(user.phoneNumber)}</div>}
            <div className="small-text">{branchText}</div>
          </div>
          <button type="button" className="profile-menu-item text-danger" onClick={onSignOut}>
            Sign Out
          </button>
        </div>
      )}
    </div>
  );
}

export default ProfileMenu;
