// Sidebar menu for every role.
// Copied from the prototype (EquipCare_Updated/shared/shell.js -> getSidebarGroups),
// but the old ".html" links are replaced by React routes.
//
// Each menu is a list of GROUPS. Each group has a title and a list of ITEMS.
// Each item has:
//   label -> text shown in the sidebar (also used as the page title)
//   path  -> the React route
//   phase -> the plan phase in which the real page will be built (see docs/00-MASTER-PLAN.md)
//
// The sidebar shows no number badges (the plan does not require them); the counts are on each dashboard.

import { matchPath } from 'react-router-dom';
import { ROLES } from './roles';

// Group Admin page paths. Exported because App.jsx and the dashboard cards link to them too.
export const ADMIN_PATHS = {
  DASHBOARD: '/admin/dashboard',
  HOSPITALS: '/admin/hospitals',
  ROLES: '/admin/roles',
  EMPLOYEES: '/admin/employees',
  POLICIES: '/admin/policies',
  AUDIT_LOGS: '/admin/audit-logs',
};

// Inventory Manager page paths (used by App.jsx and by links between inventory pages).
export const INVENTORY_PATHS = {
  DASHBOARD: '/inventory/dashboard',
  EQUIPMENT: '/inventory/equipment',
  ADD_EQUIPMENT: '/inventory/equipment/new',
  CATEGORIES_MODELS: '/inventory/categories-models',
  REQUESTS: '/inventory/requests',
  ALLOCATIONS: '/inventory/allocations',
  TRANSFERS: '/inventory/transfers',
  READINESS: '/inventory/readiness',
};

// Hospital Manager page paths.
export const HOSPITAL_PATHS = {
  DASHBOARD: '/hospital/dashboard',
  INVENTORY: '/hospital/inventory',
  RESERVES: '/hospital/reserves',
  REQUESTS: '/hospital/requests',
  DELIVERIES: '/hospital/deliveries',
  RENTAL_REQUESTS: '/hospital/rental-requests',
  RENTAL_CATALOG: '/hospital/rental-catalog',
  RENTAL_HISTORY: '/hospital/rental-history',
  RETURNS: '/hospital/returns',
  REPORTS: '/hospital/reports',
};

// External Renter page paths. CATALOG_ITEM, REQUEST_DETAILS and RENTAL_DETAILS have a ":param" part:
// build real links with buildCatalogItemPath / buildRentalRequestPath / buildRentalPath below.
export const RENTER_PATHS = {
  DASHBOARD: '/renter/dashboard',
  CATALOG: '/renter/catalog',
  CATALOG_ITEM: '/renter/catalog/:catalogItemId',
  REQUESTS: '/renter/requests',
  REQUEST_DETAILS: '/renter/requests/:requestId',
  RENTALS: '/renter/rentals',
  RENTAL_DETAILS: '/renter/rentals/:rentalId',
  TICKETS: '/renter/tickets',
  PROFILE: '/renter/profile',
};

// "/renter/catalog/RC-000001"
export function buildCatalogItemPath(catalogItemId) {
  return RENTER_PATHS.CATALOG + '/' + encodeURIComponent(catalogItemId);
}

// "/renter/requests/RR-000001"
export function buildRentalRequestPath(requestId) {
  return RENTER_PATHS.REQUESTS + '/' + encodeURIComponent(requestId);
}

// "/renter/rentals/RNT-000001"
export function buildRentalPath(rentalId) {
  return RENTER_PATHS.RENTALS + '/' + encodeURIComponent(rentalId);
}

// Logistics Team page paths.
export const LOGISTICS_PATHS = {
  DASHBOARD: '/logistics/dashboard',
  TRANSFER_ORDERS: '/logistics/transfer-orders',
  IN_TRANSIT: '/logistics/in-transit',
  RENTAL_JOBS: '/logistics/rental-jobs',
  DELIVERIES: '/logistics/deliveries',
  REPORTS: '/logistics/reports',
  SUPPORT: '/logistics/support',
};

// Maintenance (biomedical) Team page paths.
export const MAINTENANCE_PATHS = {
  DASHBOARD: '/maintenance/dashboard',
  QUEUE: '/maintenance/queue',
  CALIBRATION: '/maintenance/calibration',
  INSPECTIONS: '/maintenance/inspections',
  CERTIFICATES: '/maintenance/certificates',
};

// Sanitization Team page paths.
export const SANITIZATION_PATHS = {
  DASHBOARD: '/sanitization/dashboard',
  QUEUE: '/sanitization/queue',
  CERTIFICATES: '/sanitization/certificates',
};

const GROUP_ADMIN_MENU = [
  {
    title: 'Governance',
    items: [{ label: 'Admin Dashboard', path: ADMIN_PATHS.DASHBOARD, phase: 1 }],
  },
  {
    title: 'Organization Directory',
    items: [
      { label: 'Hospital Branches', path: ADMIN_PATHS.HOSPITALS, phase: 1 },
      { label: 'Roles & Permissions', path: ADMIN_PATHS.ROLES, phase: 1 },
      { label: 'Employees & Access', path: ADMIN_PATHS.EMPLOYEES, phase: 1 },
    ],
  },
  {
    title: 'System Controls',
    items: [
      { label: 'Platform Policies', path: ADMIN_PATHS.POLICIES, phase: 1 },
      { label: 'Audit Trail', path: ADMIN_PATHS.AUDIT_LOGS, phase: 1 },
    ],
  },
];

const INVENTORY_MANAGER_MENU = [
  {
    title: 'Overview',
    items: [{ label: 'Dashboard', path: INVENTORY_PATHS.DASHBOARD, phase: 2 }],
  },
  {
    title: 'Equipment Management',
    items: [
      { label: 'Equipment Inventory', path: INVENTORY_PATHS.EQUIPMENT, phase: 2 },
      { label: 'Add / Bulk Registration', path: INVENTORY_PATHS.ADD_EQUIPMENT, phase: 2 },
      { label: 'Categories & Models', path: INVENTORY_PATHS.CATEGORIES_MODELS, phase: 2 },
    ],
  },
  {
    title: 'Equipment Requests',
    items: [{ label: 'All Requests', path: INVENTORY_PATHS.REQUESTS, phase: 3 }],
  },
  {
    title: 'Allocation Management',
    items: [{ label: 'Allocations', path: INVENTORY_PATHS.ALLOCATIONS, phase: 3 }],
  },
  {
    title: 'Transfer Management',
    items: [{ label: 'Transfer Tracking', path: INVENTORY_PATHS.TRANSFERS, phase: 3 }],
  },
  {
    title: 'Equipment Readiness',
    items: [{ label: 'Maintenance & Calibration Status', path: INVENTORY_PATHS.READINESS, phase: 4 }],
  },
];

const HOSPITAL_MANAGER_MENU = [
  {
    title: 'Branch Overview',
    items: [{ label: 'Hospital Dashboard', path: HOSPITAL_PATHS.DASHBOARD, phase: 2 }],
  },
  {
    title: 'Branch Equipment & Sharing',
    items: [
      { label: 'My Hospital Inventory', path: HOSPITAL_PATHS.INVENTORY, phase: 2 },
      { label: 'Emergency Reserves', path: HOSPITAL_PATHS.RESERVES, phase: 2 },
      { label: 'Internal Sharing Requests', path: HOSPITAL_PATHS.REQUESTS, phase: 3 },
      { label: 'Incoming Transfers', path: HOSPITAL_PATHS.DELIVERIES, phase: 3 },
    ],
  },
  {
    title: 'Branch External Rentals',
    items: [
      { label: 'Rental Requests', path: HOSPITAL_PATHS.RENTAL_REQUESTS, phase: 5 },
      { label: 'Rental Catalog', path: HOSPITAL_PATHS.RENTAL_CATALOG, phase: 5 },
      { label: 'Rental History', path: HOSPITAL_PATHS.RENTAL_HISTORY, phase: 6 },
      { label: 'Returns & Post-Return', path: HOSPITAL_PATHS.RETURNS, phase: 6 },
      { label: 'Branch Reports', path: HOSPITAL_PATHS.REPORTS, phase: 7 },
    ],
  },
];

const MAINTENANCE_MENU = [
  {
    title: 'Biomedical Overview',
    items: [{ label: 'Maintenance Dashboard', path: MAINTENANCE_PATHS.DASHBOARD, phase: 4 }],
  },
  {
    title: 'Engineering Tasks',
    items: [
      { label: 'Maintenance & Repair Queue', path: MAINTENANCE_PATHS.QUEUE, phase: 4 },
      { label: 'Calibration Schedule', path: MAINTENANCE_PATHS.CALIBRATION, phase: 4 },
      { label: 'Safety Inspections', path: MAINTENANCE_PATHS.INSPECTIONS, phase: 4 },
      { label: 'Maintenance Certificates', path: MAINTENANCE_PATHS.CERTIFICATES, phase: 4 },
    ],
  },
];

const SANITIZATION_MENU = [
  {
    title: 'Sanitization Overview',
    items: [{ label: 'Sanitization Dashboard', path: SANITIZATION_PATHS.DASHBOARD, phase: 4 }],
  },
  {
    title: 'Cleaning & Certification',
    items: [
      { label: 'Sanitization Queue', path: SANITIZATION_PATHS.QUEUE, phase: 4 },
      { label: 'Sanitization Certificates', path: SANITIZATION_PATHS.CERTIFICATES, phase: 4 },
    ],
  },
];

const LOGISTICS_MENU = [
  {
    title: 'Dispatch Hub',
    items: [{ label: 'Logistics Dashboard', path: LOGISTICS_PATHS.DASHBOARD, phase: 3 }],
  },
  {
    title: 'Internal Sharing Transfers',
    items: [
      { label: 'Transfer Orders', path: LOGISTICS_PATHS.TRANSFER_ORDERS, phase: 3 },
      { label: 'In-Transit Tracking', path: LOGISTICS_PATHS.IN_TRANSIT, phase: 3 },
    ],
  },
  {
    title: 'External Rental Logistics',
    items: [
      { label: 'Rental Deliveries & Pickups', path: LOGISTICS_PATHS.RENTAL_JOBS, phase: 6 },
      { label: 'Active Dispatches & OTP', path: LOGISTICS_PATHS.DELIVERIES, phase: 6 },
      { label: 'Reports & Analytics', path: LOGISTICS_PATHS.REPORTS, phase: 7 },
      { label: 'Support Tickets', path: LOGISTICS_PATHS.SUPPORT, phase: 7 },
    ],
  },
];

const EXTERNAL_RENTER_MENU = [
  {
    title: 'Renter Overview',
    items: [{ label: 'Renter Dashboard', path: RENTER_PATHS.DASHBOARD, phase: 5 }],
  },
  {
    title: 'Equipment Rentals',
    items: [
      { label: 'Browse Equipment', path: RENTER_PATHS.CATALOG, phase: 5 },
      { label: 'My Requests', path: RENTER_PATHS.REQUESTS, phase: 5 },
      { label: 'Rental History', path: RENTER_PATHS.RENTALS, phase: 6 },
    ],
  },
  {
    title: 'Care & Account',
    items: [
      { label: 'Maintenance Tickets', path: RENTER_PATHS.TICKETS, phase: 6 },
      { label: 'My Profile & Cart', path: RENTER_PATHS.PROFILE, phase: 5 },
    ],
  },
];

// Pages that are NOT in the sidebar, because they show one record (their path has a ":param").
// App.jsx creates a route for each of them; the header uses the label as the page title.
const DETAIL_PAGES = {
  [ROLES.EXTERNAL_RENTER]: [
    // parentPath = the sidebar item that stays highlighted while this detail page is open.
    { label: 'Equipment Details', path: RENTER_PATHS.CATALOG_ITEM, parentPath: RENTER_PATHS.CATALOG, phase: 5 },
    { label: 'Rental Request Details', path: RENTER_PATHS.REQUEST_DETAILS, parentPath: RENTER_PATHS.REQUESTS, phase: 5 },
    { label: 'Rental Details', path: RENTER_PATHS.RENTAL_DETAILS, parentPath: RENTER_PATHS.RENTALS, phase: 6 },
  ],
};

export const MENUS = {
  [ROLES.GROUP_ADMIN]: GROUP_ADMIN_MENU,
  [ROLES.INVENTORY_MANAGER]: INVENTORY_MANAGER_MENU,
  [ROLES.HOSPITAL_MANAGER]: HOSPITAL_MANAGER_MENU,
  [ROLES.MAINTENANCE]: MAINTENANCE_MENU,
  [ROLES.SANITIZATION]: SANITIZATION_MENU,
  [ROLES.LOGISTICS]: LOGISTICS_MENU,
  [ROLES.EXTERNAL_RENTER]: EXTERNAL_RENTER_MENU,
};

// Returns every menu item of one role as a simple flat list (used to build routes).
export function getAllMenuItems(roleId) {
  const allItems = [];
  for (const group of MENUS[roleId]) {
    for (const item of group.items) {
      allItems.push(item);
    }
  }
  return allItems;
}

// The detail pages of one role (an empty list when the role has none).
export function getDetailPages(roleId) {
  return DETAIL_PAGES[roleId] || [];
}

// Which sidebar path should look "active" for a URL.
// Normal pages: the URL itself. Detail pages (with a ":param"): their parent menu item.
export function findActiveMenuPath(roleId, path) {
  for (const detailPage of getDetailPages(roleId)) {
    if (matchPath(detailPage.path, path)) {
      return detailPage.parentPath;
    }
  }
  return path;
}

// Finds the menu item (or detail page) for a URL, so the header can show the right page title.
// matchPath understands ":param" parts, so "/renter/catalog/RC-000001" finds "Equipment Details".
export function findMenuItemByPath(roleId, path) {
  const allItems = getAllMenuItems(roleId).concat(getDetailPages(roleId));
  for (const item of allItems) {
    if (matchPath(item.path, path)) {
      return item;
    }
  }
  return null;
}
