import { useEffect, useState } from 'react';
import DataTable from '../../components/common/DataTable';
import StatCard from '../../components/common/StatCard';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import TransferDetailsDrawer from '../../components/domain/TransferDetailsDrawer';
import TransferActionButtons from './TransferActionButtons';
import TransferActionModal from './TransferActionModal';
import { showLogisticsToast } from './logisticsMessages';
import * as transferService from '../../services/transferService';
import { useHospitals } from '../../hooks/useHospitals';
import { useToast } from '../../hooks/useToast';
import { TRANSFER_ORDER_STATUSES, TRANSFER_STATUSES } from '../../constants/sharing';
import { formatDate, formatText } from '../../utils/format';
import { formatRouteCodes, formatTransferAssetIds } from '../../utils/transfers';

function countByStatus(transferList, status) {
  return transferList.filter((transfer) => transfer.status === status).length;
}

/**
 * Transfer Orders ("/logistics/transfer-orders"), ported from EquipCare_Updated/logistics-team/transfer-orders.*
 * New orders created by inventory allocations: the logistics user accepts one (schedules the pickup)
 * and dispatches it. Shows transfers in PENDING_LOGISTICS and PICKUP_SCHEDULED.
 */
function LogisticsTransferOrdersPage() {
  const { showToast } = useToast();
  const { hospitalList } = useHospitals();

  const [transferList, setTransferList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  const [openAction, setOpenAction] = useState(null);
  const [selectedTransferId, setSelectedTransferId] = useState(null);

  useEffect(() => {
    loadTransfers();
  }, []);

  async function loadTransfers() {
    try {
      setIsLoading(true);
      setLoadError('');
      const transfers = await transferService.getTransfers();
      setTransferList(transfers.filter((transfer) => TRANSFER_ORDER_STATUSES.includes(transfer.status)));
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function handleActionSaved(updatedTransfer, actionName) {
    setOpenAction(null);
    showLogisticsToast(showToast, updatedTransfer, actionName);
    loadTransfers();
  }

  const columns = [
    { key: 'transferId', label: 'Transfer ID', render: (transfer) => <strong className="mono">{transfer.transferId}</strong> },
    { key: 'allocationId', label: 'Allocation', render: (transfer) => <span className="mono">{transfer.allocationId}</span> },
    {
      key: 'route',
      label: 'Route',
      render: (transfer) => <strong>{formatRouteCodes(hospitalList, transfer.sourceHospitalId, transfer.destinationHospitalId)}</strong>,
    },
    { key: 'equipmentName', label: 'Equipment' },
    { key: 'assets', label: 'Asset IDs', render: (transfer) => <span className="mono small-text">{formatTransferAssetIds(transfer)}</span> },
    { key: 'pickupDate', label: 'Pickup', render: (transfer) => formatDate(transfer.pickupDate) },
    { key: 'vehicleDetails', label: 'Vehicle', render: (transfer) => <span className="small-text">{formatText(transfer.vehicleDetails)}</span> },
    { key: 'expectedDeliveryDate', label: 'Expected Delivery', render: (transfer) => formatDate(transfer.expectedDeliveryDate) },
    { key: 'status', label: 'Status', render: (transfer) => <StatusBadge status={transfer.status} /> },
    {
      key: 'actions',
      label: 'Action',
      render: (transfer) => (
        <TransferActionButtons transfer={transfer} onAction={(actionName) => setOpenAction({ actionName, transfer })}
          onTrack={setSelectedTransferId} />
      ),
    },
  ];

  return (
    <>
      <div className="callout callout-teal">
        <span>
          <strong>Internal Sharing Transfer Orders:</strong> Accept an order to schedule the pickup, then dispatch it.
          Each asset is re-checked for safety at dispatch.
        </span>
      </div>

      <div className="kpi-grid">
        <StatCard label="Pending Logistics" value={countByStatus(transferList, TRANSFER_STATUSES.PENDING_LOGISTICS)}
          foot="Waiting to be accepted" accent="amber" />
        <StatCard label="Pickup Scheduled" value={countByStatus(transferList, TRANSFER_STATUSES.PICKUP_SCHEDULED)}
          foot="Ready to dispatch" accent="blue" />
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Open Transfer Orders ({transferList.length})</h2>
        </div>

        {isLoading && <Loader text="Loading transfer orders..." />}
        {loadError && (
          <div className="card-body">
            <ErrorMessage message={loadError} onRetry={loadTransfers} />
          </div>
        )}
        {!isLoading && !loadError && (
          <DataTable columns={columns} rows={transferList} rowKey="transferId" emptyText="No open transfer orders right now." />
        )}
      </div>

      <TransferActionModal openAction={openAction} onClose={() => setOpenAction(null)} onSaved={handleActionSaved} />

      <TransferDetailsDrawer transferId={selectedTransferId} hospitalList={hospitalList} onClose={() => setSelectedTransferId(null)} />
    </>
  );
}

export default LogisticsTransferOrdersPage;
