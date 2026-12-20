import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import DataTable from '../../components/common/DataTable';
import StatCard from '../../components/common/StatCard';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import AssetDetailsDrawer from '../../components/domain/AssetDetailsDrawer';
import TicketDetailsModal from '../../components/domain/TicketDetailsModal';
import { buildTicketColumns } from '../../components/domain/ticketColumns';
import { buildBiomedAssetColumns } from './maintenanceColumns';
import * as maintenanceService from '../../services/maintenanceService';
import * as readinessService from '../../services/readinessService';
import { useHospitals } from '../../hooks/useHospitals';
import { MAINTENANCE_PATHS } from '../../constants/menus';
import { OPEN_TICKET_STATUSES, READINESS_FILTERS } from '../../constants/maintenance';
import { DASHBOARD_RECENT_ROWS } from '../../constants/uiSettings';

/**
 * Maintenance Dashboard ("/maintenance/dashboard"), ported from EquipCare_Updated/maintenance-team/dashboard.*
 * Numbers from GET /api/maintenance/dashboard/maintenance-summary, the open tickets and the blocked assets.
 * The prototype's "returned rental units" table is not here: rental units are now normal assets (contract section 0),
 * so they already appear in the blocked-assets table.
 */
function MaintenanceDashboardPage() {
  const navigate = useNavigate();
  const { hospitalList } = useHospitals();

  const [summary, setSummary] = useState(null);
  const [openTicketList, setOpenTicketList] = useState([]);
  const [blockedAssetList, setBlockedAssetList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  const [selectedTicket, setSelectedTicket] = useState(null);
  const [selectedAssetId, setSelectedAssetId] = useState(null);

  useEffect(() => {
    loadDashboard();
  }, []);

  async function loadDashboard() {
    try {
      setIsLoading(true);
      setLoadError('');
      const [maintenanceSummary, tickets, blockedAssets] = await Promise.all([
        maintenanceService.getMaintenanceSummary(),
        maintenanceService.getTickets(),
        readinessService.getReadinessAssets(READINESS_FILTERS.BLOCKED),
      ]);
      setSummary(maintenanceSummary);
      setOpenTicketList(tickets.filter((ticket) => OPEN_TICKET_STATUSES.includes(ticket.status)));
      setBlockedAssetList(blockedAssets);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  if (isLoading) {
    return <Loader text="Loading dashboard..." />;
  }

  if (loadError) {
    return <ErrorMessage message={loadError} onRetry={loadDashboard} />;
  }

  const readiness = summary.readiness;
  const calibrationIssueCount = readiness.calibrationOverdue + readiness.calibrationDueSoon;

  const ticketColumns = buildTicketColumns(hospitalList, (ticket) => (
    <button type="button" className="btn btn-secondary btn-xs" onClick={() => setSelectedTicket(ticket)}>View Details</button>
  ));

  const assetColumns = buildBiomedAssetColumns(hospitalList, (asset) => (
    <button type="button" className="btn btn-secondary btn-xs" onClick={() => setSelectedAssetId(asset.assetId)}>Details</button>
  ));

  return (
    <>
      <div className="callout callout-teal">
        <span>
          <strong>Biomedical Engineering &amp; Safety Clearance:</strong> Inspect, repair, calibrate and clear equipment across
          all branches. Once maintenance, calibration, inspection and sanitization pass, the asset becomes Available again.
        </span>
        <Link className="btn btn-primary btn-sm" to={MAINTENANCE_PATHS.QUEUE}>Open Full Maintenance Queue</Link>
      </div>

      <div className="kpi-grid">
        <StatCard label="Open Tickets" value={summary.openTickets} foot="Open ticket queue →" accent="amber"
          onClick={() => navigate(MAINTENANCE_PATHS.QUEUE)} />
        <StatCard label="Tickets In Progress" value={summary.inProgressTickets} foot="Being serviced →" accent="blue"
          onClick={() => navigate(MAINTENANCE_PATHS.QUEUE)} />
        <StatCard label="Blocked Assets" value={readiness.blocked} foot="Biomedical clearance →" accent="red"
          onClick={() => navigate(MAINTENANCE_PATHS.QUEUE)} />
        <StatCard label="Calibration Issues" value={calibrationIssueCount} foot="Calibration schedule →" accent="blue"
          onClick={() => navigate(MAINTENANCE_PATHS.CALIBRATION)} />
        <StatCard label="Inspection Pending" value={readiness.inspectionPending} foot="Safety inspections →" accent="amber"
          onClick={() => navigate(MAINTENANCE_PATHS.INSPECTIONS)} />
        <StatCard label="Cleared Assets" value={readiness.cleared} foot="Safety cleared" accent="green" />
        <StatCard label="Certified This Month" value={summary.completedThisMonth} foot="Certificates →" accent="teal"
          onClick={() => navigate(MAINTENANCE_PATHS.CERTIFICATES)} />
        <StatCard label="Work Records This Month" value={summary.recordsThisMonth} foot="Maintenance, calibration, inspection"
          accent="navy" />
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Active Maintenance Tickets ({openTicketList.length})</h2>
          <Link className="btn btn-primary btn-xs" to={MAINTENANCE_PATHS.QUEUE}>Process Queue</Link>
        </div>
        <DataTable columns={ticketColumns} rows={openTicketList} rowKey="ticketId" pageSize={DASHBOARD_RECENT_ROWS}
          emptyText="No open maintenance tickets." />
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Priority Blocked Assets ({blockedAssetList.length})</h2>
          <Link className="btn btn-secondary btn-xs" to={MAINTENANCE_PATHS.QUEUE}>Open Queue</Link>
        </div>
        <DataTable columns={assetColumns} rows={blockedAssetList} rowKey="assetId" pageSize={DASHBOARD_RECENT_ROWS}
          emptyText="All assets are safety cleared." />
      </div>

      <TicketDetailsModal ticket={selectedTicket} hospitalList={hospitalList} onClose={() => setSelectedTicket(null)} />

      <AssetDetailsDrawer assetId={selectedAssetId} hospitalList={hospitalList} onClose={() => setSelectedAssetId(null)}
        onUpdated={loadDashboard} />
    </>
  );
}

export default MaintenanceDashboardPage;
