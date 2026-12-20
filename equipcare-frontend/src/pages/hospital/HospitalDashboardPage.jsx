import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import StatCard from '../../components/common/StatCard';
import StatusBadge from '../../components/common/StatusBadge';
import DataTable from '../../components/common/DataTable';
import Modal from '../../components/common/Modal';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import { buildHospitalReserveColumns } from './hospitalReserveColumns';
import NewRequestForm from './NewRequestForm';
import ReceiptModal from './ReceiptModal';
import HospitalTicketsCard from './HospitalTicketsCard';
import HospitalRentalSummaryCard from './HospitalRentalSummaryCard';
import { showReceiptToast } from './receiptMessages';
import * as inventoryDashboardService from '../../services/inventoryDashboardService';
import * as reserveService from '../../services/reserveService';
import * as requestService from '../../services/requestService';
import * as transferService from '../../services/transferService';
import { useAuth } from '../../hooks/useAuth';
import { useHospitals } from '../../hooks/useHospitals';
import { useToast } from '../../hooks/useToast';
import { ALERT_SEVERITY_CLASS, OPERATIONAL_STATUSES, POOL_TYPES } from '../../constants/inventory';
import { OPEN_REQUEST_STATUSES, TRANSFER_STATUSES } from '../../constants/sharing';
import { HOSPITAL_PATHS } from '../../constants/menus';
import { DASHBOARD_ALERT_LIMIT, DASHBOARD_RECENT_ROWS } from '../../constants/uiSettings';
import { formatDate, formatDateTime } from '../../utils/format';
import { getLocationCode, getLocationName } from '../../utils/lookups';
import { formatTransferAssetIds } from '../../utils/transfers';
import './HospitalDashboardPage.css';

function getCount(countMap, key) {
  return countMap[key] || 0;
}

function getAlertClass(severity) {
  return 'alert-row ' + (ALERT_SEVERITY_CLASS[severity] || ALERT_SEVERITY_CLASS.INFO);
}

/**
 * Hospital Dashboard ("/hospital/dashboard"), ported from EquipCare_Updated/hospital-manager/dashboard.*
 * Numbers for the manager's own hospital (the server limits the summary to it), the reserve status,
 * open sharing requests, deliveries waiting for receipt confirmation and the branch's external rental numbers.
 */
function HospitalDashboardPage() {
  const navigate = useNavigate();
  const { user } = useAuth();
  const { showToast } = useToast();
  const { hospitalList } = useHospitals();

  const [summary, setSummary] = useState(null);
  const [reserveList, setReserveList] = useState([]);
  const [openRequestList, setOpenRequestList] = useState([]);
  const [awaitingTransferList, setAwaitingTransferList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  const [isNewRequestOpen, setIsNewRequestOpen] = useState(false);
  const [receiptAction, setReceiptAction] = useState(null);

  useEffect(() => {
    loadDashboard(user.hospitalId);
  }, [user.hospitalId]);

  async function loadDashboard(hospitalId) {
    try {
      setIsLoading(true);
      setLoadError('');
      const [branchSummary, reserves, requests, awaitingTransfers] = await Promise.all([
        inventoryDashboardService.getInventorySummary(hospitalId),
        reserveService.getReserves(hospitalId),
        requestService.getRequests(),
        transferService.getTransfers({ status: TRANSFER_STATUSES.DELIVERED }),
      ]);
      setSummary(branchSummary);
      setReserveList(reserves);
      setOpenRequestList(requests.filter((request) => OPEN_REQUEST_STATUSES.includes(request.status)));
      setAwaitingTransferList(awaitingTransfers);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function handleRequestCreated(savedRequest) {
    setIsNewRequestOpen(false);
    showToast('Request ' + savedRequest.requestId + ' submitted to Centralized Inventory.');
    loadDashboard(user.hospitalId);
  }

  function handleReceiptSaved(updatedTransfer, accept) {
    setReceiptAction(null);
    showReceiptToast(showToast, updatedTransfer, accept);
    loadDashboard(user.hospitalId);
  }

  if (isLoading) {
    return <Loader text="Loading dashboard..." />;
  }

  if (loadError) {
    return <ErrorMessage message={loadError} onRetry={() => loadDashboard(user.hospitalId)} />;
  }

  const alertList = summary.alerts.slice(0, DASHBOARD_ALERT_LIMIT);

  const requestColumns = [
    { key: 'requestId', label: 'Request #', render: (request) => <strong className="mono">{request.requestId}</strong> },
    { key: 'equipmentName', label: 'Equipment' },
    { key: 'fulfilled', label: 'Fulfilled / Req', render: (request) => request.fulfilledQuantity + ' / ' + request.quantity },
    { key: 'priority', label: 'Priority', render: (request) => <StatusBadge status={request.priority} /> },
    { key: 'requiredBy', label: 'Required By', render: (request) => formatDate(request.requiredBy) },
    { key: 'status', label: 'Status', render: (request) => <StatusBadge status={request.status} /> },
  ];

  const deliveryColumns = [
    { key: 'transferId', label: 'Transfer ID', render: (transfer) => <strong className="mono">{transfer.transferId}</strong> },
    { key: 'source', label: 'From Source', render: (transfer) => getLocationName(hospitalList, transfer.sourceHospitalId) },
    { key: 'assets', label: 'Assets', render: (transfer) => <span className="mono small-text">{formatTransferAssetIds(transfer)}</span> },
    { key: 'deliveredAt', label: 'Delivered', render: (transfer) => <span className="small-text">{formatDateTime(transfer.deliveredAt)}</span> },
    {
      key: 'actions',
      label: 'Action',
      render: (transfer) => (
        <div className="table-actions">
          <button type="button" className="btn btn-primary btn-xs" onClick={() => setReceiptAction({ transfer, accept: true })}>
            Confirm Receipt
          </button>
          <button type="button" className="btn btn-danger btn-xs" onClick={() => setReceiptAction({ transfer, accept: false })}>
            Reject
          </button>
        </div>
      ),
    },
  ];

  return (
    <>
      <div className="callout callout-teal">
        <span>
          <strong>
            Branch Custody Scope — {getLocationName(hospitalList, user.hospitalId)} ({getLocationCode(hospitalList, user.hospitalId)}):
          </strong>{' '}
          View equipment in your branch custody, submit requests, and confirm incoming deliveries.
        </span>
        <button type="button" className="btn btn-primary btn-sm" onClick={() => setIsNewRequestOpen(true)}>
          + Request Equipment
        </button>
      </div>

      <div className="kpi-grid">
        <StatCard label="Branch Custody Units" value={summary.totalAssets} foot="View branch inventory →" accent="navy"
          onClick={() => navigate(HOSPITAL_PATHS.INVENTORY)} />
        <StatCard label="Available at Branch" value={getCount(summary.byOperationalStatus, OPERATIONAL_STATUSES.AVAILABLE)}
          foot="Ready for clinical use →" accent="green" onClick={() => navigate(HOSPITAL_PATHS.INVENTORY)} />
        <StatCard label="Currently In Use" value={getCount(summary.byOperationalStatus, OPERATIONAL_STATUSES.IN_USE)}
          foot="Local patient care →" accent="blue" onClick={() => navigate(HOSPITAL_PATHS.INVENTORY)} />
        <StatCard label="Fixed Reserve Units" value={getCount(summary.byPoolType, POOL_TYPES.FIXED_RESERVE)}
          foot="Emergency protected →" accent="teal" onClick={() => navigate(HOSPITAL_PATHS.RESERVES)} />
        <StatCard label="Maintenance Blocked" value={summary.maintenanceBlockedCount} foot="Not usable yet" accent="red" />
        <StatCard label="Reserve Violations" value={summary.reserveViolationCount} foot="Check reserves →" accent="amber"
          onClick={() => navigate(HOSPITAL_PATHS.RESERVES)} />
        <StatCard label="Open Requests" value={summary.openRequestCount} foot="Track requests →" accent="amber"
          onClick={() => navigate(HOSPITAL_PATHS.REQUESTS)} />
        <StatCard label="Awaiting Receipt" value={summary.awaitingReceiptCount} foot="Confirm deliveries →" accent="teal"
          onClick={() => navigate(HOSPITAL_PATHS.DELIVERIES)} />
      </div>

      <div className="grid-2">
        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Emergency Reserve Status</h2>
            <Link className="btn btn-secondary btn-xs" to={HOSPITAL_PATHS.RESERVES}>View All</Link>
          </div>
          <DataTable columns={buildHospitalReserveColumns()} rows={reserveList} rowKey="reserveId" pageSize={DASHBOARD_RECENT_ROWS}
            emptyText="No reserve rules configured for this branch." />
        </div>

        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Branch Alerts</h2>
            <span className={summary.alerts.length > 0 ? 'pill pill-red' : 'pill pill-green'}>{summary.alerts.length} Active</span>
          </div>
          <div className="card-body list-stack">
            {alertList.length === 0 && <div className="empty-state">No alerts for your branch right now.</div>}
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

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Deliveries Pending Branch Receipt Confirmation ({awaitingTransferList.length})</h2>
          <Link className="btn btn-secondary btn-xs" to={HOSPITAL_PATHS.DELIVERIES}>View All</Link>
        </div>
        <DataTable columns={deliveryColumns} rows={awaitingTransferList} rowKey="transferId" pageSize={DASHBOARD_RECENT_ROWS}
          emptyText="No deliveries awaiting confirmation." />
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Open Internal Sharing Requests ({openRequestList.length})</h2>
          <Link className="btn btn-secondary btn-xs" to={HOSPITAL_PATHS.REQUESTS}>View All</Link>
        </div>
        <DataTable columns={requestColumns} rows={openRequestList} rowKey="requestId" pageSize={DASHBOARD_RECENT_ROWS}
          emptyText="No open requests. Use “+ Request Equipment” to ask Centralized Inventory." />
      </div>

      <HospitalRentalSummaryCard />

      <HospitalTicketsCard hospitalList={hospitalList} />

      <Modal title="Submit Equipment Request" isOpen={isNewRequestOpen} onClose={() => setIsNewRequestOpen(false)}>
        <NewRequestForm onSaved={handleRequestCreated} onCancel={() => setIsNewRequestOpen(false)} />
      </Modal>

      <ReceiptModal receiptAction={receiptAction} onClose={() => setReceiptAction(null)} onSaved={handleReceiptSaved} />
    </>
  );
}

export default HospitalDashboardPage;
