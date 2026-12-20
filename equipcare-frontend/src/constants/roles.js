import { ROUTE_PATHS } from './routePaths';

// The 7 user roles of EquipCare.
// The values match the backend (RoleConstants.java), so never type them by hand: import from here.

export const ROLES = {
  GROUP_ADMIN: 'ROLE-ADMIN',
  INVENTORY_MANAGER: 'ROLE-INV-MGR',
  HOSPITAL_MANAGER: 'ROLE-HOSP-MGR',
  MAINTENANCE: 'ROLE-MAINT',
  SANITIZATION: 'ROLE-SANITIZATION',
  LOGISTICS: 'ROLE-LOGISTICS',
  EXTERNAL_RENTER: 'ROLE-EXTERNAL',
};

// Friendly name shown in the sidebar under the EQUIPCARE logo.
export const ROLE_LABELS = {
  [ROLES.GROUP_ADMIN]: 'Group Admin',
  [ROLES.INVENTORY_MANAGER]: 'Centralized Inventory Manager',
  [ROLES.HOSPITAL_MANAGER]: 'Hospital Manager',
  [ROLES.MAINTENANCE]: 'Maintenance Team',
  [ROLES.SANITIZATION]: 'Sanitization Team',
  [ROLES.LOGISTICS]: 'Logistics Team',
  [ROLES.EXTERNAL_RENTER]: 'External Renter',
};

// First part of the URL for each role, for example /admin/dashboard.
export const ROLE_BASE_PATH = {
  [ROLES.GROUP_ADMIN]: '/admin',
  [ROLES.INVENTORY_MANAGER]: '/inventory',
  [ROLES.HOSPITAL_MANAGER]: '/hospital',
  [ROLES.MAINTENANCE]: '/maintenance',
  [ROLES.SANITIZATION]: '/sanitization',
  [ROLES.LOGISTICS]: '/logistics',
  [ROLES.EXTERNAL_RENTER]: '/renter',
};

// The 7 roles that come with the system. They cannot be deactivated (the backend checks this too).
export const BUILT_IN_ROLE_IDS = Object.values(ROLES);

// Friendly role name for any role id. Custom roles (for example ROLE-008) show their id.
export function getRoleLabel(roleId) {
  const label = ROLE_LABELS[roleId];
  if (label) {
    return label;
  }
  return roleId;
}

// The page a user lands on right after login.
// A custom role created by the admin has no portal yet, so it goes to the "no portal" page.
export function getRoleHomePath(roleId) {
  const basePath = ROLE_BASE_PATH[roleId];
  if (!basePath) {
    return ROUTE_PATHS.NO_PORTAL;
  }
  return basePath + '/dashboard';
}
