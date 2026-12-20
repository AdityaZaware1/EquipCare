import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import DataTable from '../../components/common/DataTable';
import StatCard from '../../components/common/StatCard';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import TransferDetailsDrawer from '../../components/domain/TransferDetailsDrawer';
import TransferActionButtons from './TransferActionButtons';
import TransferActionModal from './TransferActionModal';
import LogisticsRentalOverview from './LogisticsRentalOverview';
import { showLogisticsToast } from './logisticsMessages';
import * as logisticsDashboardService from '../../services/logisticsDashboardService';
import { useHospitals } from '../../hooks/useHospitals';
import { useToast } from '../../hooks/useToast';
import { LOGISTICS_PATHS } from '../../constants/menus';
import { formatText } from '../../utils/format';
import { formatRouteCodes, formatTransferAssetIds } from '../../utils/transfers';

/**
 * Logistics Dashboard ("/logistics/dashboard"), ported from EquipCare_Updated/logistics-team/dashboard.*
 * Internal sharing: numbers from GET /api/inventory/dashboard/logistics-summary and the 5 most recent transfers.
 * External rentals: <LogisticsRentalOverview> (rental-summary numbers, pending jobs, driver availability).
 */
function LogisticsDashboardPage() {
  const navigate = useNavigate();
  const { showToast } = useToast();
  const { hospitalList } = useHospitals();

  const [summary, setSummary] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  const [openAction, setOpenAction] = useState(null);
  const [selectedTransferId, setSelectedTransferId] = useState(null);

  useEffect(() => {
    loadSummary();
  }, []);

  async function loadSummary() {
    try {
      setIsLoading(true);
      setLoadError('');
      const logisticsSummary = await logisticsDashboardService.getLogisticsSummary();
      setSummary(logisticsSummary);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function handleActionSaved(updatedTransfer, actionName) {
    setOpenAction(null);
    showLogisticsToast(showToast, updatedTransfer, actionName);
    loadSummary();
  }

  if (isLoading) {
    return <Loader text="Loading dashboard..." />;
  }

  if (loadError) {
    return <ErrorMessage message={loadError} onRetry={loadSummary} />;
  }

  const columns = [
    { key: 'transferId', label: 'Transfer ID', render: (transfer) => <strong className="mono">{transfer.transferId}</strong> },
    {
      key: 'route',
      label: 'Route',
      render: (transfer) => <strong>{formatRouteCodes(hospitalList, transfer.sourceHospitalId, transfer.destinationHospitalId)}</strong>,
    },
    { key: 'assets', label: 'Asset IDs', render: (transfer) => <span className="mono small-text">{formatTransferAssetIds(transfer)}</span> },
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
      <div className="callout callout-teal">
        <span>
          <strong>Logistics Execution Hub:</strong> Separate queues for (1) <strong>Internal Sharing Transfers</strong> between
          hospitals, and (2) <strong>External Rental Deliveries &amp; Return Pickups</strong>.
        </span>
      </div>

      <div className="kpi-grid">
        <StatCard label="Pending Transfers (Sharing)" value={summary.pendingLogistics} foot="Internal hospital sharing →"
          accent="amber" onClick={() => navigate(LOGISTICS_PATHS.TRANSFER_ORDERS)} />
        <StatCard label="Pickup Scheduled" value={summary.pickupScheduled} foot="Ready to dispatch →" accent="blue"
          onClick={() => navigate(LOGISTICS_PATHS.TRANSFER_ORDERS)} />
        <StatCard label="Transfers In Transit" value={summary.inTransit} foot="Active sharing shipments →" accent="teal"
          onClick={() => navigate(LOGISTICS_PATHS.IN_TRANSIT)} />
        <StatCard label="Delivered – Awaiting Receipt" value={summary.deliveredAwaitingReceipt} foot="Hospital to confirm →"
          accent="green" onClick={() => navigate(LOGISTICS_PATHS.IN_TRANSIT)} />
        <StatCard label="Exceptions" value={summary.exceptions} foot="Lost / damaged / delayed" accent="red" />
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Recent Internal Sharing Transfers</h2>
          <Link className="btn btn-secondary btn-xs" to={LOGISTICS_PATHS.TRANSFER_ORDERS}>View Transfer Orders</Link>
        </div>
        <DataTable columns={columns} rows={summary.recentTransfers} rowKey="transferId" emptyText="No transfers yet." />
      </div>

      <LogisticsRentalOverview />

      <TransferActionModal openAction={openAction} onClose={() => setOpenAction(null)} onSaved={handleActionSaved} />

      <TransferDetailsDrawer transferId={selectedTransferId} hospitalList={hospitalList} onClose={() => setSelectedTransferId(null)} />
    </>
  );
}

export default LogisticsDashboardPage;
