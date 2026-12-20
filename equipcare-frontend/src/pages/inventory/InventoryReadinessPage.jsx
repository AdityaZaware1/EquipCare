import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import DataTable from '../../components/common/DataTable';
import StatCard from '../../components/common/StatCard';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import AssetDetailsDrawer from '../../components/domain/AssetDetailsDrawer';
import TicketDetailsModal from '../../components/domain/TicketDetailsModal';
import { buildTicketColumns } from '../../components/domain/ticketColumns';
import * as readinessService from '../../services/readinessService';
import * as maintenanceService from '../../services/maintenanceService';
import { useHospitals } from '../../hooks/useHospitals';
import { READINESS_CHIPS, READINESS_FILTERS, READINESS_QUERY_PARAM } from '../../constants/maintenance';
import { ASSET_TABLE_PAGE_SIZE } from '../../constants/uiSettings';
import { formatDate } from '../../utils/format';
import { getLocationCode } from '../../utils/lookups';
import './InventoryReadinessPage.css';

// The earliest of the next maintenance and next calibration dates (dates are "YYYY-MM-DD" text, so text order = date order).
function getNextDueDate(asset) {
  const dueDates = [];
  if (asset.nextMaintenanceDate) {
    dueDates.push(asset.nextMaintenanceDate);
  }
  if (asset.nextCalibrationDate) {
    dueDates.push(asset.nextCalibrationDate);
  }
  if (dueDates.length === 0) {
    return null;
  }
  dueDates.sort();
  return dueDates[0];
}

function renderEligibility(asset) {
  if (asset.maintenanceBlocked) {
    return <span className="pill pill-red">Restricted</span>;
  }
  return <span className="pill pill-green">Eligible</span>;
}

/**
 * Maintenance & Calibration Status ("/inventory/readiness"), ported from EquipCare_Updated/inventory-manager/readiness.*
 * KPIs from GET /api/inventory/readiness/summary, filter chips (?filter=BLOCKED ...) that ask the server for the matching assets,
 * and the reported maintenance tickets. Read only: the inventory manager cannot clear safety checks.
 */
function InventoryReadinessPage() {
  const { hospitalList } = useHospitals();
  const [searchParams, setSearchParams] = useSearchParams();
  const activeFilter = searchParams.get(READINESS_QUERY_PARAM) || READINESS_FILTERS.ALL;

  const [summary, setSummary] = useState(null);
  const [assetList, setAssetList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  const [ticketList, setTicketList] = useState([]);
  const [ticketsError, setTicketsError] = useState('');

  const [selectedAssetId, setSelectedAssetId] = useState(null);
  const [selectedTicket, setSelectedTicket] = useState(null);

  useEffect(() => {
    loadReadiness(activeFilter);
  }, [activeFilter]);

  useEffect(() => {
    loadTickets();
  }, []);

  async function loadReadiness(filter) {
    try {
      setIsLoading(true);
      setLoadError('');
      const [readinessSummary, assets] = await Promise.all([
        readinessService.getReadinessSummary(),
        readinessService.getReadinessAssets(filter),
      ]);
      setSummary(readinessSummary);
      setAssetList(assets);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  // Tickets come from another service; if it is down, the readiness table still works.
  async function loadTickets() {
    try {
      setTicketsError('');
      const tickets = await maintenanceService.getTickets();
      setTicketList(tickets);
    } catch (error) {
      setTicketsError(error.message);
    }
  }

  // Changing the filter changes the URL (?filter=...), which reloads the list through the useEffect above.
  function selectFilter(filter) {
    if (filter === READINESS_FILTERS.ALL) {
      setSearchParams({});
      return;
    }
    setSearchParams({ [READINESS_QUERY_PARAM]: filter });
  }

  function getChipCount(chip) {
    if (!summary || !chip.summaryKey) {
      return null;
    }
    return summary[chip.summaryKey];
  }

  function renderChip(chip) {
    const count = getChipCount(chip);
    const className = chip.filter === activeFilter ? 'readiness-chip active' : 'readiness-chip';
    return (
      <button key={chip.filter || 'all'} type="button" className={className} aria-pressed={chip.filter === activeFilter}
        onClick={() => selectFilter(chip.filter)}>
        {chip.label}
        {count !== null && <span className="readiness-chip-count">{count}</span>}
      </button>
    );
  }

  const assetColumns = [
    { key: 'assetId', label: 'Asset ID', render: (asset) => <strong className="mono">{asset.assetId}</strong> },
    { key: 'equipmentName', label: 'Equipment Name' },
    { key: 'location', label: 'Location', render: (asset) => getLocationCode(hospitalList, asset.currentHospitalId) },
    { key: 'maintenanceStatus', label: 'Maintenance', render: (asset) => <StatusBadge status={asset.maintenanceStatus} /> },
    { key: 'calibrationStatus', label: 'Calibration', render: (asset) => <StatusBadge status={asset.calibrationStatus} /> },
    { key: 'inspectionStatus', label: 'Inspection', render: (asset) => <StatusBadge status={asset.inspectionStatus} /> },
    { key: 'sanitizationStatus', label: 'Sanitization', render: (asset) => <StatusBadge status={asset.sanitizationStatus} /> },
    { key: 'nextDue', label: 'Next Due', render: (asset) => <span className="mono">{formatDate(getNextDueDate(asset))}</span> },
    { key: 'eligibility', label: 'Eligibility', render: renderEligibility },
    {
      key: 'actions',
      label: 'Action',
      render: (asset) => (
        <button type="button" className="btn btn-secondary btn-xs" onClick={() => setSelectedAssetId(asset.assetId)}>Inspect Certs</button>
      ),
    },
  ];

  const ticketColumns = buildTicketColumns(hospitalList, (ticket) => (
    <button type="button" className="btn btn-secondary btn-xs" onClick={() => setSelectedTicket(ticket)}>View Details</button>
  ));

  // KPI cards = every chip that has a count in the summary. Clicking a card selects that filter.
  const kpiChips = READINESS_CHIPS.filter((chip) => chip.summaryKey);

  return (
    <>
      {summary && (
        <div className="kpi-grid">
          {kpiChips.map((chip) => (
            <StatCard key={chip.filter} label={chip.label} value={summary[chip.summaryKey]} accent={chip.accent}
              onClick={() => selectFilter(chip.filter)} />
          ))}
        </div>
      )}

      <div className="callout callout-info">
        <span>
          <strong>Read-Only Safety Enforcement:</strong> Eligibility is calculated by the server from Maintenance, Calibration,
          Inspection and Sanitization records. Inventory Managers cannot falsify clearance.
        </span>
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Equipment Safety &amp; Allocation Readiness ({assetList.length})</h2>
        </div>
        <div className="readiness-chip-bar">{READINESS_CHIPS.map(renderChip)}</div>
        {isLoading && <Loader text="Loading readiness..." />}
        {loadError && (
          <div className="card-body">
            <ErrorMessage message={loadError} onRetry={() => loadReadiness(activeFilter)} />
          </div>
        )}
        {!isLoading && !loadError && (
          <DataTable columns={assetColumns} rows={assetList} rowKey="assetId" pageSize={ASSET_TABLE_PAGE_SIZE}
            emptyText="No assets match this readiness filter." />
        )}
      </div>

      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Reported Maintenance Tickets ({ticketList.length})</h2>
            <p className="card-subtitle">Which stakeholder raised each maintenance ticket, for which hospital and equipment</p>
          </div>
        </div>
        {ticketsError && (
          <div className="card-body">
            <ErrorMessage message={ticketsError} onRetry={loadTickets} />
          </div>
        )}
        {!ticketsError && (
          <DataTable columns={ticketColumns} rows={ticketList} rowKey="ticketId" emptyText="No maintenance tickets reported." />
        )}
      </div>

      <AssetDetailsDrawer assetId={selectedAssetId} hospitalList={hospitalList} onClose={() => setSelectedAssetId(null)}
        onUpdated={() => loadReadiness(activeFilter)} />

      <TicketDetailsModal ticket={selectedTicket} hospitalList={hospitalList} onClose={() => setSelectedTicket(null)} />
    </>
  );
}

export default InventoryReadinessPage;
