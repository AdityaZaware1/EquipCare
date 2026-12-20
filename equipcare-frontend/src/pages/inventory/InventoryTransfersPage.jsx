import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import DataTable from '../../components/common/DataTable';
import StatCard from '../../components/common/StatCard';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import TransferDetailsDrawer from '../../components/domain/TransferDetailsDrawer';
import * as transferService from '../../services/transferService';
import { useHospitals } from '../../hooks/useHospitals';
import { SHARING_QUERY_PARAMS, TRANSFER_STATUSES, TRANSFER_STATUS_OPTIONS } from '../../constants/sharing';
import { getStatusLabel } from '../../constants/statuses';
import { formatDate, formatText } from '../../utils/format';
import { getLocationCode } from '../../utils/lookups';
import { formatTransferAssetIds } from '../../utils/transfers';
import './InventoryTransfersPage.css';

// One KPI card per transfer stage (label, status, colour), same order as the prototype.
const STAGE_CARDS = [
  { label: 'Pending Logistics', status: TRANSFER_STATUSES.PENDING_LOGISTICS, accent: 'amber' },
  { label: 'Pickup Scheduled', status: TRANSFER_STATUSES.PICKUP_SCHEDULED, accent: 'blue' },
  { label: 'In Transit', status: TRANSFER_STATUSES.IN_TRANSIT, accent: 'teal' },
  { label: 'Delivery Pending Receipt', status: TRANSFER_STATUSES.DELIVERED, accent: 'teal' },
  { label: 'Completed (Received)', status: TRANSFER_STATUSES.RECEIVED, accent: 'green' },
  { label: 'Exceptions', status: TRANSFER_STATUSES.EXCEPTION, accent: 'red' },
];

function countByStatus(transferList, status) {
  return transferList.filter((transfer) => transfer.status === status).length;
}

/**
 * Transfer Tracking ("/inventory/transfers"), ported from EquipCare_Updated/inventory-manager/transfers.*
 * The inventory manager supervises every physical movement done by the Logistics Team.
 * ?status=IN_TRANSIT pre-selects the stage filter (used by dashboard links).
 */
function InventoryTransfersPage() {
  const { hospitalList } = useHospitals();
  const [searchParams] = useSearchParams();

  const [transferList, setTransferList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [statusFilter, setStatusFilter] = useState(searchParams.get(SHARING_QUERY_PARAMS.STATUS) || '');
  const [selectedTransferId, setSelectedTransferId] = useState(null);

  useEffect(() => {
    loadTransfers();
  }, []);

  async function loadTransfers() {
    try {
      setIsLoading(true);
      setLoadError('');
      const transfers = await transferService.getTransfers();
      setTransferList(transfers);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  let filteredTransfers = transferList;
  if (statusFilter) {
    filteredTransfers = transferList.filter((transfer) => transfer.status === statusFilter);
  }

  const columns = [
    { key: 'transferId', label: 'Transfer ID', render: (transfer) => <strong className="mono">{transfer.transferId}</strong> },
    { key: 'allocationId', label: 'Allocation', render: (transfer) => <span className="mono">{transfer.allocationId}</span> },
    { key: 'source', label: 'Source', render: (transfer) => getLocationCode(hospitalList, transfer.sourceHospitalId) },
    {
      key: 'destination',
      label: 'Destination',
      render: (transfer) => <strong>{getLocationCode(hospitalList, transfer.destinationHospitalId)}</strong>,
    },
    { key: 'assets', label: 'Assets', render: (transfer) => <span className="mono small-text">{formatTransferAssetIds(transfer)}</span> },
    { key: 'quantity', label: 'Qty', render: (transfer) => transfer.assets.length },
    { key: 'logisticsUserId', label: 'Logistics Staff', render: (transfer) => formatText(transfer.logisticsUserId) },
    { key: 'dispatchedAt', label: 'Dispatch', render: (transfer) => formatDate(transfer.dispatchedAt) },
    { key: 'expectedDeliveryDate', label: 'Expected', render: (transfer) => formatDate(transfer.expectedDeliveryDate) },
    { key: 'status', label: 'Status', render: (transfer) => <StatusBadge status={transfer.status} /> },
    {
      key: 'actions',
      label: 'Action',
      render: (transfer) => (
        <div className="table-actions">
          <button type="button" className="btn btn-secondary btn-xs" onClick={() => setSelectedTransferId(transfer.transferId)}>
            Track
          </button>
        </div>
      ),
    },
  ];

  return (
    <>
      <div className="kpi-grid">
        {STAGE_CARDS.map((card) => (
          <StatCard key={card.status} label={card.label} value={countByStatus(transferList, card.status)} accent={card.accent}
            onClick={() => setStatusFilter(card.status)} />
        ))}
      </div>

      <div className="callout callout-info">
        <span>
          <strong>Custody Rule:</strong> Dispatch sets assets to <span className="mono">IN_TRANSIT</span> without increasing
          destination stock. Destination custody updates ONLY after Hospital Manager receipt confirmation.
        </span>
      </div>

      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Transfer Supervision ({filteredTransfers.length})</h2>
            <p className="card-subtitle">Physical movements coordinated by Logistics Team</p>
          </div>
          <select aria-label="Filter by stage" className="transfers-status-filter" value={statusFilter}
            onChange={(event) => setStatusFilter(event.target.value)}>
            <option value="">All Stages</option>
            {TRANSFER_STATUS_OPTIONS.map((status) => (
              <option key={status} value={status}>{getStatusLabel(status)}</option>
            ))}
          </select>
        </div>

        {isLoading && <Loader text="Loading transfers..." />}
        {loadError && (
          <div className="card-body">
            <ErrorMessage message={loadError} onRetry={loadTransfers} />
          </div>
        )}
        {!isLoading && !loadError && (
          <DataTable columns={columns} rows={filteredTransfers} rowKey="transferId" emptyText="No transfers match this stage." />
        )}
      </div>

      <TransferDetailsDrawer transferId={selectedTransferId} hospitalList={hospitalList} onClose={() => setSelectedTransferId(null)} />
    </>
  );
}

export default InventoryTransfersPage;
