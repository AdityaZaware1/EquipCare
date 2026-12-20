import { Navigate, Route, Routes } from 'react-router-dom';
import AppLayout from './components/layout/AppLayout';
import ProtectedRoute from './routes/ProtectedRoute';
import ComingSoonPage from './pages/ComingSoonPage';
import LandingPage from './pages/public/LandingPage';
import SignInPage from './pages/public/SignInPage';
import SignUpPage from './pages/public/SignUpPage';
import NoPortalPage from './pages/public/NoPortalPage';
import AdminDashboardPage from './pages/admin/AdminDashboardPage';
import HospitalsPage from './pages/admin/HospitalsPage';
import RolesPage from './pages/admin/RolesPage';
import EmployeesPage from './pages/admin/EmployeesPage';
import PoliciesPage from './pages/admin/PoliciesPage';
import AuditLogsPage from './pages/admin/AuditLogsPage';
import InventoryDashboardPage from './pages/inventory/InventoryDashboardPage';
import EquipmentInventoryPage from './pages/inventory/EquipmentInventoryPage';
import AddEquipmentPage from './pages/inventory/AddEquipmentPage';
import CategoriesModelsPage from './pages/inventory/CategoriesModelsPage';
import HospitalDashboardPage from './pages/hospital/HospitalDashboardPage';
import HospitalInventoryPage from './pages/hospital/HospitalInventoryPage';
import HospitalReservesPage from './pages/hospital/HospitalReservesPage';
import HospitalRequestsPage from './pages/hospital/HospitalRequestsPage';
import HospitalDeliveriesPage from './pages/hospital/HospitalDeliveriesPage';
import InventoryRequestsPage from './pages/inventory/InventoryRequestsPage';
import InventoryAllocationsPage from './pages/inventory/InventoryAllocationsPage';
import InventoryTransfersPage from './pages/inventory/InventoryTransfersPage';
import LogisticsDashboardPage from './pages/logistics/LogisticsDashboardPage';
import LogisticsTransferOrdersPage from './pages/logistics/LogisticsTransferOrdersPage';
import LogisticsInTransitPage from './pages/logistics/LogisticsInTransitPage';
import InventoryReadinessPage from './pages/inventory/InventoryReadinessPage';
import MaintenanceDashboardPage from './pages/maintenance/MaintenanceDashboardPage';
import MaintenanceQueuePage from './pages/maintenance/MaintenanceQueuePage';
import CalibrationSchedulePage from './pages/maintenance/CalibrationSchedulePage';
import SafetyInspectionsPage from './pages/maintenance/SafetyInspectionsPage';
import MaintenanceCertificatesPage from './pages/maintenance/MaintenanceCertificatesPage';
import SanitizationDashboardPage from './pages/sanitization/SanitizationDashboardPage';
import SanitizationQueuePage from './pages/sanitization/SanitizationQueuePage';
import SanitizationCertificatesPage from './pages/sanitization/SanitizationCertificatesPage';
import RenterDashboardPage from './pages/renter/RenterDashboardPage';
import RenterCatalogPage from './pages/renter/RenterCatalogPage';
import EquipmentDetailsPage from './pages/renter/EquipmentDetailsPage';
import RenterRequestsPage from './pages/renter/RenterRequestsPage';
import RenterRequestDetailsPage from './pages/renter/RenterRequestDetailsPage';
import RenterProfilePage from './pages/renter/RenterProfilePage';
import HospitalRentalRequestsPage from './pages/hospital/HospitalRentalRequestsPage';
import HospitalRentalCatalogPage from './pages/hospital/HospitalRentalCatalogPage';
import LogisticsRentalJobsPage from './pages/logistics/LogisticsRentalJobsPage';
import LogisticsDeliveriesPage from './pages/logistics/LogisticsDeliveriesPage';
import RenterRentalsPage from './pages/renter/RenterRentalsPage';
import RenterRentalDetailsPage from './pages/renter/RenterRentalDetailsPage';
import RenterTicketsPage from './pages/renter/RenterTicketsPage';
import HospitalRentalHistoryPage from './pages/hospital/HospitalRentalHistoryPage';
import HospitalReturnsPage from './pages/hospital/HospitalReturnsPage';
import LogisticsReportsPage from './pages/logistics/LogisticsReportsPage';
import LogisticsSupportPage from './pages/logistics/LogisticsSupportPage';
import HospitalReportsPage from './pages/hospital/HospitalReportsPage';
import { ROLES, ROLE_BASE_PATH, getRoleHomePath } from './constants/roles';
import {
  ADMIN_PATHS,
  HOSPITAL_PATHS,
  INVENTORY_PATHS,
  LOGISTICS_PATHS,
  MAINTENANCE_PATHS,
  RENTER_PATHS,
  SANITIZATION_PATHS,
  getAllMenuItems,
  getDetailPages,
} from './constants/menus';
import { ROUTE_PATHS } from './constants/routePaths';

// Menu paths (and detail page paths) that already have a real page. Every other menu item shows "Coming soon".
// Add a line here each time a new page is built.
const BUILT_PAGES = {
  [ADMIN_PATHS.DASHBOARD]: AdminDashboardPage,
  [ADMIN_PATHS.HOSPITALS]: HospitalsPage,
  [ADMIN_PATHS.ROLES]: RolesPage,
  [ADMIN_PATHS.EMPLOYEES]: EmployeesPage,
  [ADMIN_PATHS.POLICIES]: PoliciesPage,
  [ADMIN_PATHS.AUDIT_LOGS]: AuditLogsPage,

  // Phase 2: inventory master data
  [INVENTORY_PATHS.DASHBOARD]: InventoryDashboardPage,
  [INVENTORY_PATHS.EQUIPMENT]: EquipmentInventoryPage,
  [INVENTORY_PATHS.ADD_EQUIPMENT]: AddEquipmentPage,
  [INVENTORY_PATHS.CATEGORIES_MODELS]: CategoriesModelsPage,
  [HOSPITAL_PATHS.DASHBOARD]: HospitalDashboardPage,
  [HOSPITAL_PATHS.INVENTORY]: HospitalInventoryPage,
  [HOSPITAL_PATHS.RESERVES]: HospitalReservesPage,

  // Phase 3: internal sharing workflow
  [HOSPITAL_PATHS.REQUESTS]: HospitalRequestsPage,
  [HOSPITAL_PATHS.DELIVERIES]: HospitalDeliveriesPage,
  [INVENTORY_PATHS.REQUESTS]: InventoryRequestsPage,
  [INVENTORY_PATHS.ALLOCATIONS]: InventoryAllocationsPage,
  [INVENTORY_PATHS.TRANSFERS]: InventoryTransfersPage,
  [LOGISTICS_PATHS.DASHBOARD]: LogisticsDashboardPage,
  [LOGISTICS_PATHS.TRANSFER_ORDERS]: LogisticsTransferOrdersPage,
  [LOGISTICS_PATHS.IN_TRANSIT]: LogisticsInTransitPage,

  // Phase 4: maintenance & sanitization (hospital inventory got new actions, no new route)
  [INVENTORY_PATHS.READINESS]: InventoryReadinessPage,
  [MAINTENANCE_PATHS.DASHBOARD]: MaintenanceDashboardPage,
  [MAINTENANCE_PATHS.QUEUE]: MaintenanceQueuePage,
  [MAINTENANCE_PATHS.CALIBRATION]: CalibrationSchedulePage,
  [MAINTENANCE_PATHS.INSPECTIONS]: SafetyInspectionsPage,
  [MAINTENANCE_PATHS.CERTIFICATES]: MaintenanceCertificatesPage,
  [SANITIZATION_PATHS.DASHBOARD]: SanitizationDashboardPage,
  [SANITIZATION_PATHS.QUEUE]: SanitizationQueuePage,
  [SANITIZATION_PATHS.CERTIFICATES]: SanitizationCertificatesPage,

  // Phase 5: rental marketplace (renter side + hospital approvals and catalog)
  [RENTER_PATHS.DASHBOARD]: RenterDashboardPage,
  [RENTER_PATHS.CATALOG]: RenterCatalogPage,
  [RENTER_PATHS.CATALOG_ITEM]: EquipmentDetailsPage,
  [RENTER_PATHS.REQUESTS]: RenterRequestsPage,
  [RENTER_PATHS.REQUEST_DETAILS]: RenterRequestDetailsPage,
  [RENTER_PATHS.PROFILE]: RenterProfilePage,
  [HOSPITAL_PATHS.RENTAL_REQUESTS]: HospitalRentalRequestsPage,
  [HOSPITAL_PATHS.RENTAL_CATALOG]: HospitalRentalCatalogPage,

  // Phase 6: rental operations (logistics jobs and OTP deliveries, renter rentals and tickets, hospital returns)
  [LOGISTICS_PATHS.RENTAL_JOBS]: LogisticsRentalJobsPage,
  [LOGISTICS_PATHS.DELIVERIES]: LogisticsDeliveriesPage,
  [RENTER_PATHS.RENTALS]: RenterRentalsPage,
  [RENTER_PATHS.RENTAL_DETAILS]: RenterRentalDetailsPage,
  [RENTER_PATHS.TICKETS]: RenterTicketsPage,
  [HOSPITAL_PATHS.RENTAL_HISTORY]: HospitalRentalHistoryPage,
  [HOSPITAL_PATHS.RETURNS]: HospitalReturnsPage,

  // Phase 7: reports and support tickets (the admin's "Scheduled Jobs" card is on the existing dashboard)
  [LOGISTICS_PATHS.REPORTS]: LogisticsReportsPage,
  [LOGISTICS_PATHS.SUPPORT]: LogisticsSupportPage,
  [HOSPITAL_PATHS.REPORTS]: HospitalReportsPage,
};

// Returns the page to show for one menu item.
function renderMenuPage(menuItem) {
  const PageComponent = BUILT_PAGES[menuItem.path];
  if (PageComponent) {
    return <PageComponent />;
  }
  return <ComingSoonPage menuItem={menuItem} />;
}

/**
 * All the pages (routes) of the app.
 *
 * Public pages: "/", "/signin", "/signup".
 * For each role we create:
 *   - a layout route, for example "/admin", protected so only that role can open it,
 *     that shows the Sidebar + Header
 *   - one child route per sidebar menu item, for example "/admin/hospitals"
 *   - one child route per detail page (not in the sidebar), for example "/renter/catalog/:catalogItemId"
 */
function App() {
  const allRoleIds = Object.values(ROLES);

  return (
    <Routes>
      <Route path={ROUTE_PATHS.LANDING} element={<LandingPage />} />
      <Route path={ROUTE_PATHS.SIGN_IN} element={<SignInPage />} />
      <Route path={ROUTE_PATHS.SIGN_UP} element={<SignUpPage />} />
      <Route
        path={ROUTE_PATHS.NO_PORTAL}
        element={
          <ProtectedRoute>
            <NoPortalPage />
          </ProtectedRoute>
        }
      />

      {allRoleIds.map((roleId) => (
        <Route
          key={roleId}
          path={ROLE_BASE_PATH[roleId]}
          element={
            <ProtectedRoute allowedRoles={[roleId]}>
              {/* key={roleId} gives each role its own fresh layout (so the sidebar state is not shared between roles). */}
              <AppLayout key={roleId} roleId={roleId} />
            </ProtectedRoute>
          }
        >
          {/* "/admin" on its own goes to "/admin/dashboard" */}
          <Route index element={<Navigate to={getRoleHomePath(roleId)} replace />} />

          {getAllMenuItems(roleId).map((menuItem) => (
            <Route key={menuItem.path} path={menuItem.path} element={renderMenuPage(menuItem)} />
          ))}

          {/* Detail pages, for example "/renter/requests/:requestId" (the page reads the id with useParams) */}
          {getDetailPages(roleId).map((detailPage) => (
            <Route key={detailPage.path} path={detailPage.path} element={renderMenuPage(detailPage)} />
          ))}
        </Route>
      ))}

      {/* Any unknown URL goes back to the landing page */}
      <Route path="*" element={<Navigate to={ROUTE_PATHS.LANDING} replace />} />
    </Routes>
  );
}

export default App;
