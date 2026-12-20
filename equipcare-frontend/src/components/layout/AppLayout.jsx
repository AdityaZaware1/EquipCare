import { useState } from 'react';
import { Outlet, useLocation } from 'react-router-dom';
import Sidebar from './Sidebar';
import Header from './Header';
import { findMenuItemByPath } from '../../constants/menus';
import { useAuth } from '../../hooks/useAuth';
import './AppLayout.css';

/**
 * The frame around every logged-in page: Sidebar on the left, Header on top,
 * and the current page in the middle (<Outlet /> = "put the child page here").
 *
 * Props:
 *   roleId -> which role's menu and title to use
 */
function AppLayout({ roleId }) {
  const location = useLocation();
  const { logout } = useAuth();

  // Only used on small screens, where the sidebar slides in and out.
  const [isSidebarOpen, setIsSidebarOpen] = useState(false);

  // The page title comes from the menu, so we never write it twice.
  const currentMenuItem = findMenuItemByPath(roleId, location.pathname);
  const pageTitle = currentMenuItem ? currentMenuItem.label : 'EquipCare';

  return (
    <div className="app-shell">
      <Sidebar
        roleId={roleId}
        isOpen={isSidebarOpen}
        onClose={() => setIsSidebarOpen(false)}
        onLogout={logout}
      />

      <div className="main-wrapper">
        <Header pageTitle={pageTitle} onMenuClick={() => setIsSidebarOpen(true)} />
        <main className="main-content">
          <Outlet />
        </main>
      </div>
    </div>
  );
}

export default AppLayout;
