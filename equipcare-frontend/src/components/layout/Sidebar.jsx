import { useState } from 'react';
import { NavLink, useLocation } from 'react-router-dom';
import { MENUS, findActiveMenuPath } from '../../constants/menus';
import { ROLE_LABELS } from '../../constants/roles';

/**
 * The dark-blue menu on the left side of every logged-in page.
 * Same look as the prototype (shared/shell.js), built with React.
 *
 * Props:
 *   roleId   -> which role's menu to show
 *   isOpen   -> on small screens, is the menu slid open?
 *   onClose  -> called when the user closes the menu on small screens
 *   onLogout -> called when the user clicks Logout
 */
function Sidebar({ roleId, isOpen, onClose, onLogout }) {
  const location = useLocation();
  const menuGroups = MENUS[roleId];
  // On a detail page (e.g. /renter/catalog/RC-000001) this is the parent item (/renter/catalog).
  const activeMenuPath = findActiveMenuPath(roleId, location.pathname);

  // Which groups are folded closed. At the start, every group is open
  // except the ones that do not contain the current page.
  const [collapsedGroups, setCollapsedGroups] = useState(() => {
    const initiallyCollapsed = {};
    for (const group of menuGroups) {
      const hasCurrentPage = group.items.some((item) => item.path === activeMenuPath);
      initiallyCollapsed[group.title] = !hasCurrentPage;
    }
    return initiallyCollapsed;
  });

  function toggleGroup(groupTitle) {
    setCollapsedGroups({
      ...collapsedGroups,
      [groupTitle]: !collapsedGroups[groupTitle],
    });
  }

  // Highlight the item for the current page (or the parent item of a detail page).
  function getNavItemClass(itemPath) {
    if (itemPath === activeMenuPath) {
      return 'nav-item active';
    }
    return 'nav-item';
  }

  return (
    <aside className={isOpen ? 'sidebar open' : 'sidebar'} aria-label="Main navigation">
      <div className="sidebar-header">
        <div className="sidebar-brand">
          <div className="brand-icon-sm" aria-hidden="true">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round">
              <path d="M12 3v18M3 12h18" />
            </svg>
          </div>
          <div>
            <div className="sidebar-title">EQUIPCARE</div>
            <div className="sidebar-role-tag">{ROLE_LABELS[roleId]}</div>
          </div>
        </div>
        <button type="button" className="icon-btn mobile-only" aria-label="Close menu" onClick={onClose}>
          &times;
        </button>
      </div>

      <nav className="sidebar-nav">
        {menuGroups.map((group) => {
          const isCollapsed = collapsedGroups[group.title];
          return (
            <div key={group.title} className={isCollapsed ? 'nav-group collapsed' : 'nav-group'}>
              <button
                type="button"
                className="nav-group-toggle"
                aria-expanded={!isCollapsed}
                onClick={() => toggleGroup(group.title)}
              >
                <span>{group.title}</span>
                <span className="nav-chevron">&#9662;</span>
              </button>

              <div className="nav-list">
                {group.items.map((item) => (
                  <NavLink key={item.path} to={item.path} className={getNavItemClass(item.path)} onClick={onClose}>
                    <span>{item.label}</span>
                  </NavLink>
                ))}
              </div>
            </div>
          );
        })}
      </nav>

      <div className="sidebar-footer">
        <div className="org-ownership-pill">
          <span className="dot-teal"></span>
          <span>Central Ownership Active</span>
        </div>
        <button type="button" className="btn btn-danger btn-sm btn-block" onClick={onLogout}>
          Logout
        </button>
      </div>
    </aside>
  );
}

export default Sidebar;
