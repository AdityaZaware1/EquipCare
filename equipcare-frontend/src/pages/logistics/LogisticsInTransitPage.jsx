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
import { IN_TRANSIT_PAGE_STATUSES, TRANSFER_STATUSES } from '../../constants/sharing';
import { formatDate, formatDateTime, formatText } from '../../utils/format';
import { formatRouteCodes, formatTransferAssetIds } from '../../utils/transfers';

function countByStatus(transferList, status) {
  return transferList.filter((transfer) => transfer.status === status).length;
}

/**
 * In-Transit Tracking ("/logistics/in-transit"), ported from EquipCare_Updated/logistics-team/in-transit.*
 * Shipments on the road (IN_TRANSIT) and delivered ones waiting for hospital receipt (DELIVERED).
 * The logistics user marks a shipment delivered (condition + transport cost) or reports an exception.
 */
function LogisticsInTransitPage() {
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
      setTransferList(transfers.filter((transfer) => IN_TRANSIT_PAGE_STATUSES.includes(transfer.status)));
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
    {
      key: 'route',
      label: 'Route',
      render: (transfer) => formatRouteCodes(hospitalList, transfer.sourceHospitalId, transfer.destinationHospitalId),
    },
    { key: 'assets', label: 'Asset IDs', render: (transfer) => <span className="mono small-text">{formatTransferAssetIds(transfer)}</span> },
    { key: 'dispatchedAt', label: 'Dispatch Date', render: (transfer) => formatDateTime(transfer.dispatchedAt) },
    { key: 'expectedDeliveryDate', label: 'Expected', render: (transfer) => formatDate(transfer.expectedDeliveryDate) },
    { key: 'vehicleDetails', label: 'Vehicle', render: (transfer) => <span className="small-text">{formatText(transfer.vehicleDetails)}</span> },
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
      <div className="callout callout-info">
        <span>
          <strong>Custody Rule:</strong> Delivered shipments stay in logistics custody until the destination hospital
          manager confirms receipt.
        </span>
      </div>

      <div className="kpi-grid">
        <StatCard label="In Transit" value={countByStatus(transferList, TRANSFER_STATUSES.IN_TRANSIT)} foot="On the road" accent="teal" />
        <StatCard label="Delivered – Awaiting Receipt" value={countByStatus(transferList, TRANSFER_STATUSES.DELIVERED)}
          foot="Hospital to confirm" accent="green" />
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Active Transit &amp; Deliveries ({transferList.length})</h2>
        </div>

        {isLoading && <Loader text="Loading shipments..." />}
        {loadError && (
          <div className="card-body">
            <ErrorMessage message={loadError} onRetry={loadTransfers} />
          </div>
        )}
        {!isLoading && !loadError && (
          <DataTable columns={columns} rows={transferList} rowKey="transferId" emptyText="No shipments in transit right now." />
        )}
      </div>

      <TransferActionModal openAction={openAction} onClose={() => setOpenAction(null)} onSaved={handleActionSaved} />

      <TransferDetailsDrawer transferId={selectedTransferId} hospitalList={hospitalList} onClose={() => setSelectedTransferId(null)} />
    </>
  );
}

export default LogisticsInTransitPage;
