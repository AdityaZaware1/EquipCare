import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import StatCard from '../../components/common/StatCard';
import DataTable from '../../components/common/DataTable';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import DonutChart from '../../components/charts/DonutChart';
import BarList from '../../components/charts/BarList';
import * as inventoryDashboardService from '../../services/inventoryDashboardService';
import { useHospitals } from '../../hooks/useHospitals';
import {
  ALERT_SEVERITY_CLASS,
  CATEGORY_PAGE_TABS,
  CATEGORY_PAGE_TAB_PARAM,
  CENTRAL_HOSPITAL_FILTER,
  EQUIPMENT_FILTER_PARAMS,
  OPERATIONAL_STATUSES,
  POOL_TYPES,
} from '../../constants/inventory';
import { SHARING_QUERY_PARAMS, TRANSFER_STATUSES } from '../../constants/sharing';
import { POOL_CHART_ITEMS, STATUS_CHART_GROUPS } from '../../constants/chartColors';
import { INVENTORY_PATHS } from '../../constants/menus';
import { DASHBOARD_ALERT_LIMIT } from '../../constants/uiSettings';
import { getLocationCode, getLocationName } from '../../utils/lookups';
import { buildPathWithQuery } from '../../utils/urls';
import './InventoryDashboardPage.css';

// Link to the equipment list with one filter, for example ?pool=FIXED_RESERVE.
function equipmentLink(paramName, value) {
  return buildPathWithQuery(INVENTORY_PATHS.EQUIPMENT, { [paramName]: value });
}

function getCount(countMap, key) {
  return countMap[key] || 0;
}

// Donut segments: one per status group (several statuses can be added together).
function buildStatusSegments(summary) {
  const segments = [];
  for (const group of STATUS_CHART_GROUPS) {
    let groupTotal = 0;
    for (const status of group.statuses) {
      groupTotal = groupTotal + getCount(summary.byOperationalStatus, status);
    }
    segments.push({ label: group.label, value: groupTotal, color: group.color });
  }
  return segments;
}

function buildPoolBars(summary) {
  return POOL_CHART_ITEMS.map((item) => ({
    label: item.label,
    value: getCount(summary.byPoolType, item.poolType),
    color: item.color,
  }));
}

// Link to the transfer list with one stage selected, for example ?status=DELIVERED.
function transfersLink(status) {
  return buildPathWithQuery(INVENTORY_PATHS.TRANSFERS, { [SHARING_QUERY_PARAMS.STATUS]: status });
}

// CSS class of one alert row (urgent / warning / info).
function getAlertClass(severity) {
  return 'alert-row ' + (ALERT_SEVERITY_CLASS[severity] || ALERT_SEVERITY_CLASS.INFO);
}

/**
 * Inventory Manager Dashboard ("/inventory/dashboard"), ported from EquipCare_Updated/inventory-manager/dashboard.*
 * All numbers come from GET /api/inventory/dashboard/summary (including the Phase 3 request / transfer counts).
 */
function InventoryDashboardPage() {
  const navigate = useNavigate();
  const { hospitalList } = useHospitals();

  const [summary, setSummary] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  useEffect(() => {
    loadSummary();
  }, []);

  async function loadSummary() {
    try {
      setIsLoading(true);
      setLoadError('');
      const inventorySummary = await inventoryDashboardService.getInventorySummary();
      setSummary(inventorySummary);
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
    return <ErrorMessage message={loadError} onRetry={loadSummary} />;
  }

  const custodyColumns = [
    {
      key: 'hospitalId',
      label: 'Hospital / Hub',
      render: (row) => (
        <span>
          <strong>{getLocationName(hospitalList, row.hospitalId)}</strong>{' '}
          <span className="muted-text small-text">({getLocationCode(hospitalList, row.hospitalId)})</span>
        </span>
      ),
    },
    { key: 'assetCount', label: 'Total Equipment', render: (row) => <strong>{row.assetCount}</strong> },
    {
      key: 'actions',
      label: 'Action',
      render: (row) => (
        <div className="table-actions">
          <Link className="btn btn-secondary btn-xs"
            to={equipmentLink(EQUIPMENT_FILTER_PARAMS.HOSPITAL, row.hospitalId || CENTRAL_HOSPITAL_FILTER)}>
            View Assets
          </Link>
        </div>
      ),
    },
  ];

  // The table needs a unique key per row; the central warehouse row has hospitalId = null.
  const custodyRows = summary.byHospital.map((row) => ({ ...row, rowKey: row.hospitalId || CENTRAL_HOSPITAL_FILTER }));
  const alertList = summary.alerts.slice(0, DASHBOARD_ALERT_LIMIT);
  const reservesLink = buildPathWithQuery(INVENTORY_PATHS.CATEGORIES_MODELS, {
    [CATEGORY_PAGE_TAB_PARAM]: CATEGORY_PAGE_TABS.RESERVES,
  });

  return (
    <>
      <div className="callout callout-teal">
        <span>
          <strong>Centralized Equipment Governance Active:</strong> All {summary.totalAssets} active assets are owned by the
          central healthcare organization. Hospital branches hold custody only.
        </span>
        <div className="inventory-dashboard-actions">
          <Link className="btn btn-primary btn-sm" to={INVENTORY_PATHS.ADD_EQUIPMENT}>+ Register Equipment</Link>
          <Link className="btn btn-secondary btn-sm" to={INVENTORY_PATHS.REQUESTS}>Review Requests ({summary.openRequestCount})</Link>
        </div>
      </div>

      <div className="kpi-grid">
        <StatCard label="Total Equipment" value={summary.totalAssets} foot="All active units →" accent="navy"
          onClick={() => navigate(INVENTORY_PATHS.EQUIPMENT)} />
        <StatCard label="Available Equipment" value={getCount(summary.byOperationalStatus, OPERATIONAL_STATUSES.AVAILABLE)}
          foot="Ready for assignment →" accent="green"
          onClick={() => navigate(equipmentLink(EQUIPMENT_FILTER_PARAMS.STATUS, OPERATIONAL_STATUSES.AVAILABLE))} />
        <StatCard label="Hospital Fixed Reserve" value={getCount(summary.byPoolType, POOL_TYPES.FIXED_RESERVE)}
          foot="Emergency protected →" accent="blue"
          onClick={() => navigate(equipmentLink(EQUIPMENT_FILTER_PARAMS.POOL, POOL_TYPES.FIXED_RESERVE))} />
        <StatCard label="Internal Sharing Pool" value={getCount(summary.byPoolType, POOL_TYPES.INTERNAL_SHARING)}
          foot="Cross-branch shareable →" accent="teal"
          onClick={() => navigate(equipmentLink(EQUIPMENT_FILTER_PARAMS.POOL, POOL_TYPES.INTERNAL_SHARING))} />
        <StatCard label="Hospital Rental Fleet" value={getCount(summary.byPoolType, POOL_TYPES.RENTAL_POOL)}
          foot="Managed per hospital branch →" accent="navy"
          onClick={() => navigate(equipmentLink(EQUIPMENT_FILTER_PARAMS.POOL, POOL_TYPES.RENTAL_POOL))} />
        <StatCard label="In Transit" value={getCount(summary.byOperationalStatus, OPERATIONAL_STATUSES.IN_TRANSIT)}
          foot="Logistics custody →" accent="teal"
          onClick={() => navigate(equipmentLink(EQUIPMENT_FILTER_PARAMS.STATUS, OPERATIONAL_STATUSES.IN_TRANSIT))} />
        <StatCard label="Maintenance Blocked" value={summary.maintenanceBlockedCount} foot="Excluded from allocation" accent="red" />
        <StatCard label="Reserve Violations" value={summary.reserveViolationCount} foot="Check reserve rules →" accent="amber"
          onClick={() => navigate(reservesLink)} />
        <StatCard label="Open Requests" value={summary.openRequestCount} foot="Needs inventory review →" accent="amber"
          onClick={() => navigate(INVENTORY_PATHS.REQUESTS)} />
        <StatCard label="Urgent Requests" value={summary.urgentRequestCount} foot="Open URGENT priority →" accent="red"
          onClick={() => navigate(INVENTORY_PATHS.REQUESTS)} />
        <StatCard label="Active Transfers" value={summary.activeTransferCount} foot="Logistics pipeline →" accent="blue"
          onClick={() => navigate(INVENTORY_PATHS.TRANSFERS)} />
        <StatCard label="Awaiting Receipt" value={summary.awaitingReceiptCount} foot="Delivered, not yet received →" accent="teal"
          onClick={() => navigate(transfersLink(TRANSFER_STATUSES.DELIVERED))} />
      </div>

      <div className="grid-2">
        <div className="card">
          <div className="card-header">
            <div>
              <h2 className="card-title">Equipment Operational Status</h2>
              <p className="card-subtitle">Real-time readiness breakdown across individual units</p>
            </div>
          </div>
          <div className="card-body">
            <DonutChart segments={buildStatusSegments(summary)} centerText="Active Units" ariaLabel="Operational status" />
          </div>
        </div>

        <div className="card">
          <div className="card-header">
            <div>
              <h2 className="card-title">Inventory Pool Distribution</h2>
              <p className="card-subtitle">Active assets across Fixed Reserve, Sharing, and Rental pools</p>
            </div>
          </div>
          <div className="card-body">
            <BarList items={buildPoolBars(summary)} />
          </div>
        </div>
      </div>

      <div className="grid-2">
        <div className="card">
          <div className="card-header">
            <div>
              <h2 className="card-title">Hospital-Wise Inventory Custody Summary</h2>
              <p className="card-subtitle">Current custody across branches &amp; Central Storage</p>
            </div>
          </div>
          <DataTable columns={custodyColumns} rows={custodyRows} rowKey="rowKey" emptyText="No equipment registered yet." />
        </div>

        <div className="card">
          <div className="card-header">
            <div>
              <h2 className="card-title">Operational &amp; Safety Alerts</h2>
              <p className="card-subtitle">Urgent requests, calibration expiries, reserve breaches, pending receipts</p>
            </div>
            <span className={summary.alerts.length > 0 ? 'pill pill-red' : 'pill pill-green'}>
              {summary.alerts.length} Active
            </span>
          </div>
          <div className="card-body list-stack">
            {alertList.length === 0 && <div className="empty-state">No operational alerts right now.</div>}
            {alertList.map((alert, alertIndex) => (
              // Alerts have no id; their position in the list is stable for one load.
              <div key={alertIndex} className={getAlertClass(alert.severity)}>
                <div>
                  <strong className="small-text">{alert.title}</strong>
                  <div className="muted-text small-text">{alert.detail}</div>
                </div>
                {alert.linkPath && <Link className="btn btn-secondary btn-xs" to={alert.linkPath}>Inspect</Link>}
              </div>
            ))}
          </div>
        </div>
      </div>
    </>
  );
}

export default InventoryDashboardPage;
