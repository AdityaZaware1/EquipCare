import { useEffect, useState } from 'react';
import DataTable from '../../components/common/DataTable';
import Drawer from '../../components/common/Drawer';
import KeyValue from '../../components/common/KeyValue';
import Modal from '../../components/common/Modal';
import ReasonForm from '../../components/common/ReasonForm';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import TransferDetailsDrawer from '../../components/domain/TransferDetailsDrawer';
import * as allocationService from '../../services/allocationService';
import { useHospitals } from '../../hooks/useHospitals';
import { useToast } from '../../hooks/useToast';
import { ALLOCATION_STATUS_OPTIONS, CANCELLABLE_ALLOCATION_STATUSES } from '../../constants/sharing';
import { getStatusLabel } from '../../constants/statuses';
import { formatDate, formatText } from '../../utils/format';
import { getLocationCode, getLocationName } from '../../utils/lookups';
import './InventoryAllocationsPage.css';

/**
 * Allocation Management ("/inventory/allocations"), ported from EquipCare_Updated/inventory-manager/allocations.*
 * Every approved request creates one allocation per source (with its transfer order).
 * The manager can open the details and cancel an allocation before it is dispatched.
 */
function InventoryAllocationsPage() {
  const { showToast } = useToast();
  const { hospitalList } = useHospitals();

  const [allocationList, setAllocationList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [statusFilter, setStatusFilter] = useState('');

  const [selectedAllocation, setSelectedAllocation] = useState(null);
  const [allocationToCancel, setAllocationToCancel] = useState(null);
  const [selectedTransferId, setSelectedTransferId] = useState(null);

  useEffect(() => {
    loadAllocations();
  }, []);

  async function loadAllocations() {
    try {
      setIsLoading(true);
      setLoadError('');
      const allocations = await allocationService.getAllocations();
      setAllocationList(allocations);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function openCancel(allocation) {
    setSelectedAllocation(null);
    setAllocationToCancel(allocation);
  }

  function openTransfer(transferId) {
    setSelectedAllocation(null);
    setSelectedTransferId(transferId);
  }

  function handleAllocationCancelled(cancelledAllocation) {
    setAllocationToCancel(null);
    showToast('Allocation ' + cancelledAllocation.allocationId + ' cancelled. Reserved units are available again.');
    loadAllocations();
  }

  function renderAllocationDetails() {
    if (!selectedAllocation) {
      return null;
    }
    const allocation = selectedAllocation;
    const canCancel = CANCELLABLE_ALLOCATION_STATUSES.includes(allocation.status);

    return (
      <div className="allocation-drawer-content">
        <div className="card">
          <div className="card-body">
            <div className="kv-grid">
              <KeyValue label="Request Ref"><span className="mono">{allocation.requestId}</span></KeyValue>
              <KeyValue label="Status"><StatusBadge status={allocation.status} /></KeyValue>
              <KeyValue label="Source">{getLocationName(hospitalList, allocation.sourceHospitalId)}</KeyValue>
              <KeyValue label="Destination">{getLocationName(hospitalList, allocation.destinationHospitalId)}</KeyValue>
              <KeyValue label="Equipment">{allocation.equipmentName}</KeyValue>
              <KeyValue label="Approved By">{formatText(allocation.allocatedBy)}</KeyValue>
              <KeyValue label="Allocation Date">{formatDate(allocation.allocationDate)}</KeyValue>
              <KeyValue label="Expected Delivery">{formatDate(allocation.expectedDeliveryDate)}</KeyValue>
              <KeyValue label="Asset IDs"><span className="mono">{allocation.assetIds.join(', ')}</span></KeyValue>
              <KeyValue label="Transfer Order">
                <span className="mono">{formatText(allocation.transferId)}</span>{' '}
                {allocation.transferStatus && <StatusBadge status={allocation.transferStatus} />}
              </KeyValue>
            </div>
            {allocation.notes && (
              <div className="small-text allocation-drawer-notes"><strong>Notes:</strong> {allocation.notes}</div>
            )}
          </div>
        </div>

        <div className="allocation-drawer-actions">
          {allocation.transferId && (
            <button type="button" className="btn btn-secondary btn-sm" onClick={() => openTransfer(allocation.transferId)}>
              Track Transfer
            </button>
          )}
          {canCancel && (
            <button type="button" className="btn btn-danger btn-sm" onClick={() => openCancel(allocation)}>
              Cancel Allocation / Release Hold
            </button>
          )}
        </div>
      </div>
    );
  }

  let filteredAllocations = allocationList;
  if (statusFilter) {
    filteredAllocations = allocationList.filter((allocation) => allocation.status === statusFilter);
  }

  const columns = [
    { key: 'allocationId', label: 'Allocation ID', render: (allocation) => <strong className="mono">{allocation.allocationId}</strong> },
    { key: 'requestId', label: 'Request Ref', render: (allocation) => <span className="mono">{allocation.requestId}</span> },
    { key: 'source', label: 'Source', render: (allocation) => getLocationCode(hospitalList, allocation.sourceHospitalId) },
    {
      key: 'destination',
      label: 'Destination',
      render: (allocation) => <strong>{getLocationCode(hospitalList, allocation.destinationHospitalId)}</strong>,
    },
    { key: 'equipmentName', label: 'Equipment' },
    { key: 'assetIds', label: 'Asset IDs', render: (allocation) => <span className="mono small-text">{allocation.assetIds.join(', ')}</span> },
    { key: 'quantity', label: 'Qty', render: (allocation) => <strong>{allocation.assetIds.length}</strong> },
    { key: 'allocationDate', label: 'Allocation Date', render: (allocation) => formatDate(allocation.allocationDate) },
    { key: 'status', label: 'Status', render: (allocation) => <StatusBadge status={allocation.status} /> },
    {
      key: 'actions',
      label: 'Action',
      render: (allocation) => (
        <div className="table-actions">
          <button type="button" className="btn btn-secondary btn-xs" onClick={() => setSelectedAllocation(allocation)}>
            Details
          </button>
        </div>
      ),
    },
  ];

  return (
    <>
      <div className="callout callout-info">
        <span>
          <strong>Automated Allocation → Transfer Pipeline:</strong> Approving a request automatically reserves Asset IDs,
          creates an Allocation, and generates a Logistics Transfer Order. Allocations transfer custody only — organizational
          ownership remains centralized with no automatic return.
        </span>
      </div>

      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Centralized Allocations</h2>
            <p className="card-subtitle">{filteredAllocations.length} allocation records</p>
          </div>
          <select aria-label="Filter by status" className="allocations-status-filter" value={statusFilter}
            onChange={(event) => setStatusFilter(event.target.value)}>
            <option value="">All Statuses</option>
            {ALLOCATION_STATUS_OPTIONS.map((status) => (
              <option key={status} value={status}>{getStatusLabel(status)}</option>
            ))}
          </select>
        </div>

        {isLoading && <Loader text="Loading allocations..." />}
        {loadError && (
          <div className="card-body">
            <ErrorMessage message={loadError} onRetry={loadAllocations} />
          </div>
        )}
        {!isLoading && !loadError && (
          <DataTable columns={columns} rows={filteredAllocations} rowKey="allocationId" emptyText="No allocations yet." />
        )}
      </div>

      <Drawer isOpen={Boolean(selectedAllocation)} kicker="ALLOCATION DETAILS"
        title={selectedAllocation ? selectedAllocation.allocationId : ''} onClose={() => setSelectedAllocation(null)}>
        {renderAllocationDetails()}
      </Drawer>

      {allocationToCancel && (
        <Modal title={'Cancel Allocation — ' + allocationToCancel.allocationId} isOpen onClose={() => setAllocationToCancel(null)}>
          <ReasonForm
            introText={'Release the hold on ' + allocationToCancel.assetIds.join(', ') +
              '? The units become available again and the transfer order is cancelled.'}
            reasonLabel="Cancellation Reason"
            placeholder="e.g., Source hospital needs the units back"
            confirmLabel="Cancel Allocation"
            onConfirm={(reason) => allocationService.cancelAllocation(allocationToCancel.allocationId, reason)}
            onSaved={handleAllocationCancelled}
            onCancel={() => setAllocationToCancel(null)}
          />
        </Modal>
      )}

      <TransferDetailsDrawer transferId={selectedTransferId} hospitalList={hospitalList} onClose={() => setSelectedTransferId(null)} />
    </>
  );
}

export default InventoryAllocationsPage;
