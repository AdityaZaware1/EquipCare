import { useEffect, useState } from 'react';
import DataTable from '../../components/common/DataTable';
import Modal from '../../components/common/Modal';
import ReasonForm from '../../components/common/ReasonForm';
import StatCard from '../../components/common/StatCard';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import TransferDetailsDrawer from '../../components/domain/TransferDetailsDrawer';
import NewRequestForm from './NewRequestForm';
import * as requestService from '../../services/requestService';
import { useHospitals } from '../../hooks/useHospitals';
import { useToast } from '../../hooks/useToast';
import { CANCELLABLE_REQUEST_STATUSES, OPEN_REQUEST_STATUSES, REQUEST_STATUSES, REQUEST_STATUS_OPTIONS } from '../../constants/sharing';
import { getStatusLabel } from '../../constants/statuses';
import { formatDate, formatText } from '../../utils/format';
import './HospitalRequestsPage.css';

function countByStatus(requestList, statusList) {
  return requestList.filter((request) => statusList.includes(request.status)).length;
}

/**
 * Internal Sharing Requests ("/hospital/requests"), ported from EquipCare_Updated/hospital-manager/requests.*
 * The hospital manager asks Centralized Inventory for equipment, follows the status, and can cancel
 * a request that is still waiting. The server only returns requests of the manager's own hospital.
 */
function HospitalRequestsPage() {
  const { showToast } = useToast();
  const { hospitalList } = useHospitals();

  const [requestList, setRequestList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [statusFilter, setStatusFilter] = useState('');

  const [isNewRequestOpen, setIsNewRequestOpen] = useState(false);
  const [requestToCancel, setRequestToCancel] = useState(null);
  const [selectedTransferId, setSelectedTransferId] = useState(null);

  useEffect(() => {
    loadRequests();
  }, []);

  async function loadRequests() {
    try {
      setIsLoading(true);
      setLoadError('');
      const requests = await requestService.getRequests();
      setRequestList(requests);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function handleRequestCreated(savedRequest) {
    setIsNewRequestOpen(false);
    showToast('Request ' + savedRequest.requestId + ' submitted to Centralized Inventory.');
    loadRequests();
  }

  function handleRequestCancelled(cancelledRequest) {
    setRequestToCancel(null);
    showToast('Request ' + cancelledRequest.requestId + ' cancelled.');
    loadRequests();
  }

  // Small list of the transfers created for a request; clicking one opens the tracking drawer.
  function renderTransfers(request) {
    const allocationsWithTransfer = request.allocations.filter((allocation) => allocation.transferId);
    if (allocationsWithTransfer.length === 0) {
      return <span className="muted-text small-text">—</span>;
    }
    return (
      <div className="hospital-requests-transfer-list">
        {allocationsWithTransfer.map((allocation) => (
          <button key={allocation.allocationId} type="button" className="btn btn-link mono small-text"
            onClick={() => setSelectedTransferId(allocation.transferId)}>
            {allocation.transferId} <StatusBadge status={allocation.transferStatus} />
          </button>
        ))}
      </div>
    );
  }

  let filteredRequests = requestList;
  if (statusFilter) {
    filteredRequests = requestList.filter((request) => request.status === statusFilter);
  }

  const columns = [
    {
      key: 'requestId',
      label: 'Request #',
      render: (request) => (
        <span>
          <strong className="mono">{request.requestId}</strong>
          <div className="small-text muted-text">{formatDate(request.createdAt)}</div>
        </span>
      ),
    },
    {
      key: 'equipmentName',
      label: 'Equipment',
      render: (request) => (
        <span>
          {request.equipmentName}
          <div className="small-text muted-text">{request.categoryName}</div>
        </span>
      ),
    },
    {
      key: 'fulfilled',
      label: 'Fulfilled / Req',
      render: (request) => <strong>{request.fulfilledQuantity} / {request.quantity}</strong>,
    },
    { key: 'priority', label: 'Priority', render: (request) => <StatusBadge status={request.priority} /> },
    { key: 'requiredBy', label: 'Required By', render: (request) => formatDate(request.requiredBy) },
    { key: 'status', label: 'Status', render: (request) => <StatusBadge status={request.status} /> },
    {
      key: 'decisionNotes',
      label: 'Decision Notes',
      render: (request) => <span className="small-text">{formatText(request.decisionNotes)}</span>,
    },
    { key: 'transfers', label: 'Transfers', render: renderTransfers },
    {
      key: 'actions',
      label: 'Action',
      render: (request) => {
        if (!CANCELLABLE_REQUEST_STATUSES.includes(request.status)) {
          return <span className="muted-text small-text">—</span>;
        }
        return (
          <div className="table-actions">
            <button type="button" className="btn btn-danger btn-xs" onClick={() => setRequestToCancel(request)}>
              Cancel
            </button>
          </div>
        );
      },
    },
  ];

  return (
    <>
      <div className="callout callout-info">
        <span>
          <strong>Internal Sharing:</strong> Request equipment from Centralized Inventory. Approved units are reserved,
          shipped by the Logistics Team, and appear under <strong>Incoming Transfers</strong> for your receipt confirmation.
        </span>
      </div>

      <div className="kpi-grid">
        <StatCard label="Total Requests" value={requestList.length} accent="navy" />
        <StatCard label="Open Requests" value={countByStatus(requestList, OPEN_REQUEST_STATUSES)} accent="amber" />
        <StatCard label="Approved" value={countByStatus(requestList, [REQUEST_STATUSES.APPROVED])} accent="green" />
        <StatCard label="Rejected / Cancelled" accent="slate"
          value={countByStatus(requestList, [REQUEST_STATUSES.REJECTED, REQUEST_STATUSES.CANCELLED])} />
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">My Hospital Requests ({filteredRequests.length})</h2>
          <div className="hospital-requests-toolbar">
            <select aria-label="Filter by status" value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}>
              <option value="">All Statuses</option>
              {REQUEST_STATUS_OPTIONS.map((status) => (
                <option key={status} value={status}>{getStatusLabel(status)}</option>
              ))}
            </select>
            <button type="button" className="btn btn-primary btn-sm" onClick={() => setIsNewRequestOpen(true)}>
              + Submit Equipment Request
            </button>
          </div>
        </div>

        {isLoading && <Loader text="Loading requests..." />}
        {loadError && (
          <div className="card-body">
            <ErrorMessage message={loadError} onRetry={loadRequests} />
          </div>
        )}
        {!isLoading && !loadError && (
          <DataTable columns={columns} rows={filteredRequests} rowKey="requestId"
            emptyText="No requests yet. Use “+ Submit Equipment Request” to ask Centralized Inventory for equipment." />
        )}
      </div>

      <Modal title="Submit Equipment Request" isOpen={isNewRequestOpen} onClose={() => setIsNewRequestOpen(false)}>
        <NewRequestForm onSaved={handleRequestCreated} onCancel={() => setIsNewRequestOpen(false)} />
      </Modal>

      {requestToCancel && (
        <Modal title={'Cancel Request — ' + requestToCancel.requestId} isOpen onClose={() => setRequestToCancel(null)}>
          <ReasonForm
            introText={'Cancel the request for ' + requestToCancel.quantity + ' × ' + requestToCancel.equipmentName + '?'}
            reasonLabel="Cancellation Reason"
            placeholder="e.g., Patient transferred / need covered locally"
            confirmLabel="Cancel Request"
            onConfirm={(reason) => requestService.cancelRequest(requestToCancel.requestId, reason)}
            onSaved={handleRequestCancelled}
            onCancel={() => setRequestToCancel(null)}
          />
        </Modal>
      )}

      <TransferDetailsDrawer transferId={selectedTransferId} hospitalList={hospitalList} onClose={() => setSelectedTransferId(null)} />
    </>
  );
}

export default HospitalRequestsPage;
