import { useEffect, useState } from 'react';
import DataTable from '../../components/common/DataTable';
import StatCard from '../../components/common/StatCard';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import TransferDetailsDrawer from '../../components/domain/TransferDetailsDrawer';
import ReceiptModal from './ReceiptModal';
import { showReceiptToast } from './receiptMessages';
import * as transferService from '../../services/transferService';
import { useAuth } from '../../hooks/useAuth';
import { useHospitals } from '../../hooks/useHospitals';
import { useToast } from '../../hooks/useToast';
import { ON_THE_WAY_TRANSFER_STATUSES, TRANSFER_STATUSES } from '../../constants/sharing';
import { formatDate, formatDateTime } from '../../utils/format';
import { getLocationCode, getLocationName } from '../../utils/lookups';
import { formatTransferAssetIds } from '../../utils/transfers';

function countByStatus(transferList, status) {
  return transferList.filter((transfer) => transfer.status === status).length;
}

/**
 * Incoming Transfers ("/hospital/deliveries"), ported from EquipCare_Updated/hospital-manager/deliveries.*
 * Transfers coming to this hospital. When logistics marks one DELIVERED, the manager confirms receipt
 * (custody moves to this branch) or rejects it (units are quarantined). The server only returns
 * transfers whose destination is the manager's own hospital.
 */
function HospitalDeliveriesPage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const { hospitalList } = useHospitals();

  const [transferList, setTransferList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  const [receiptAction, setReceiptAction] = useState(null);
  const [selectedTransferId, setSelectedTransferId] = useState(null);

  useEffect(() => {
    loadTransfers();
  }, []);

  async function loadTransfers() {
    try {
      setIsLoading(true);
      setLoadError('');
      const transfers = await transferService.getTransfers();
      // Cancelled transfers never arrive, so they are not shown (same as the prototype).
      const visibleTransfers = transfers.filter((transfer) => transfer.status !== TRANSFER_STATUSES.CANCELLED);
      setTransferList(visibleTransfers);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function handleReceiptSaved(updatedTransfer, accept) {
    setReceiptAction(null);
    showReceiptToast(showToast, updatedTransfer, accept);
    loadTransfers();
  }

  const columns = [
    { key: 'transferId', label: 'Transfer ID', render: (transfer) => <strong className="mono">{transfer.transferId}</strong> },
    {
      key: 'source',
      label: 'From Source',
      render: (transfer) => (
        <span>
          {getLocationName(hospitalList, transfer.sourceHospitalId)}{' '}
          <span className="muted-text small-text">({getLocationCode(hospitalList, transfer.sourceHospitalId)})</span>
        </span>
      ),
    },
    { key: 'equipmentName', label: 'Equipment' },
    { key: 'assets', label: 'Assets', render: (transfer) => <span className="mono small-text">{formatTransferAssetIds(transfer)}</span> },
    { key: 'expectedDeliveryDate', label: 'Expected', render: (transfer) => formatDate(transfer.expectedDeliveryDate) },
    { key: 'deliveredAt', label: 'Delivered', render: (transfer) => formatDateTime(transfer.deliveredAt) },
    { key: 'status', label: 'Status', render: (transfer) => <StatusBadge status={transfer.status} /> },
    {
      key: 'actions',
      label: 'Action',
      render: (transfer) => (
        <div className="table-actions">
          {transfer.status === TRANSFER_STATUSES.DELIVERED && (
            <>
              <button type="button" className="btn btn-primary btn-xs" onClick={() => setReceiptAction({ transfer, accept: true })}>
                Confirm Receipt
              </button>
              <button type="button" className="btn btn-danger btn-xs" onClick={() => setReceiptAction({ transfer, accept: false })}>
                Reject
              </button>
            </>
          )}
          <button type="button" className="btn btn-secondary btn-xs" onClick={() => setSelectedTransferId(transfer.transferId)}>
            Track
          </button>
        </div>
      ),
    },
  ];

  const awaitingCount = countByStatus(transferList, TRANSFER_STATUSES.DELIVERED);
  const onTheWayCount = transferList.filter((transfer) => ON_THE_WAY_TRANSFER_STATUSES.includes(transfer.status)).length;

  return (
    <>
      <div className="callout callout-info">
        <span>
          <strong>Formal Receipt Rule:</strong> Confirming receipt transfers custody to{' '}
          <strong>{getLocationName(hospitalList, user.hospitalId)}</strong> while keeping organizational ownership centralized
          (no automatic return created).
        </span>
      </div>

      <div className="kpi-grid">
        <StatCard label="Awaiting Your Receipt" value={awaitingCount} foot="Delivered by logistics" accent="teal" />
        <StatCard label="On the Way" value={onTheWayCount} foot="Scheduled or in transit" accent="blue" />
        <StatCard label="Received" value={countByStatus(transferList, TRANSFER_STATUSES.RECEIVED)} accent="green" />
        <StatCard label="Exceptions" value={countByStatus(transferList, TRANSFER_STATUSES.EXCEPTION)} accent="red" />
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Incoming Transfers to {getLocationCode(hospitalList, user.hospitalId)} ({transferList.length})</h2>
        </div>

        {isLoading && <Loader text="Loading incoming transfers..." />}
        {loadError && (
          <div className="card-body">
            <ErrorMessage message={loadError} onRetry={loadTransfers} />
          </div>
        )}
        {!isLoading && !loadError && (
          <DataTable columns={columns} rows={transferList} rowKey="transferId" emptyText="No incoming transfers for your branch." />
        )}
      </div>

      <ReceiptModal receiptAction={receiptAction} onClose={() => setReceiptAction(null)} onSaved={handleReceiptSaved} />

      <TransferDetailsDrawer transferId={selectedTransferId} hospitalList={hospitalList} onClose={() => setSelectedTransferId(null)} />
    </>
  );
}

export default HospitalDeliveriesPage;
