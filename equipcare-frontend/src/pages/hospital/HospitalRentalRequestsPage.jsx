import { useEffect, useState } from 'react';
import DataTable from '../../components/common/DataTable';
import FilterBar from '../../components/common/FilterBar';
import Modal from '../../components/common/Modal';
import StatCard from '../../components/common/StatCard';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import RentalDecisionForm from './RentalDecisionForm';
import RentalRequestSummary from './RentalRequestSummary';
import * as rentalRequestService from '../../services/rentalRequestService';
import { useToast } from '../../hooks/useToast';
import { DECIDABLE_RENTAL_REQUEST_STATUSES, RENTAL_REQUEST_STATUSES, RENTAL_REQUEST_STATUS_OPTIONS } from '../../constants/rental';
import { getStatusLabel } from '../../constants/statuses';
import { formatCurrency, formatDate } from '../../utils/format';
import { getUniqueValues } from '../../utils/lookups';
import { formatRentalPeriod } from '../../utils/rentals';

const EMPTY_FILTERS = { search: '', status: '', displayName: '' };

// Filter fields; the equipment list is built from the loaded requests.
function buildFilterFields(requestList) {
  const equipmentOptions = getUniqueValues(requestList, 'displayName').map((name) => ({ value: name, label: name }));
  return [
    { name: 'search', label: 'Search', type: 'search', placeholder: 'Request ID / equipment / renter...' },
    {
      name: 'status',
      label: 'Status',
      type: 'select',
      allLabel: 'All Statuses',
      options: RENTAL_REQUEST_STATUS_OPTIONS.map((status) => ({ value: status, label: getStatusLabel(status) })),
    },
    { name: 'displayName', label: 'Equipment', type: 'select', allLabel: 'All Equipment', options: equipmentOptions },
  ];
}

// True when the request passes every filter of the filter bar.
function requestMatchesFilters(request, filterValues) {
  if (filterValues.status && request.status !== filterValues.status) {
    return false;
  }
  if (filterValues.displayName && request.displayName !== filterValues.displayName) {
    return false;
  }
  const cleanSearch = filterValues.search.trim().toLowerCase();
  if (cleanSearch === '') {
    return true;
  }
  const searchableText = [request.requestId, request.displayName, request.renterName, request.facilityName].join(' ').toLowerCase();
  return searchableText.includes(cleanSearch);
}

function countByStatus(requestList, status) {
  return requestList.filter((request) => request.status === status).length;
}

/**
 * Rental Requests ("/hospital/rental-requests"), ported from EquipCare_Updated/hospital-manager/rental-requests.html.
 * External rental requests for equipment owned by the manager's own hospital (the server limits the list).
 * Pending requests can be approved (rental contract → Logistics) or rejected (notes required).
 */
function HospitalRentalRequestsPage() {
  const { showToast } = useToast();

  const [requestList, setRequestList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [filterValues, setFilterValues] = useState(EMPTY_FILTERS);

  // { request, approve } while the Approve / Reject window is open.
  const [decision, setDecision] = useState(null);
  const [requestToView, setRequestToView] = useState(null);

  useEffect(() => {
    loadRequests();
  }, []);

  async function loadRequests() {
    try {
      setIsLoading(true);
      setLoadError('');
      const requests = await rentalRequestService.getRentalRequests();
      setRequestList(requests);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function handleFilterChange(fieldName, newValue) {
    setFilterValues({ ...filterValues, [fieldName]: newValue });
  }

  function handleDecisionSaved(updatedRequest) {
    setDecision(null);
    if (updatedRequest.status === RENTAL_REQUEST_STATUSES.APPROVED) {
      showToast('Approved ' + updatedRequest.requestId + ' — rental ' + updatedRequest.rentalId + ' is awaiting dispatch by Logistics.');
    } else {
      showToast('Rejected ' + updatedRequest.requestId + '; the equipment is available again.');
    }
    loadRequests();
  }

  function renderActions(request) {
    if (DECIDABLE_RENTAL_REQUEST_STATUSES.includes(request.status)) {
      return (
        <div className="table-actions">
          <button type="button" className="btn btn-primary btn-xs" onClick={() => setDecision({ request, approve: true })}>Approve</button>
          <button type="button" className="btn btn-danger btn-xs" onClick={() => setDecision({ request, approve: false })}>Reject</button>
        </div>
      );
    }
    return (
      <div className="table-actions">
        <button type="button" className="btn btn-secondary btn-xs" onClick={() => setRequestToView(request)}>View Details</button>
      </div>
    );
  }

  const columns = [
    {
      key: 'requestId',
      label: 'Request ID',
      render: (request) => (
        <span>
          <strong className="mono">{request.requestId}</strong>
          <div className="small-text muted-text">{formatDate(request.createdAt)}</div>
        </span>
      ),
    },
    {
      key: 'displayName',
      label: 'Equipment',
      render: (request) => (
        <span>
          <strong>{request.displayName}</strong>
          <div className="small-text muted-text mono">{request.assetId}</div>
        </span>
      ),
    },
    {
      key: 'renterName',
      label: 'Requested By',
      render: (request) => (
        <span>
          {request.renterName}
          <div className="small-text muted-text">{request.facilityName}</div>
        </span>
      ),
    },
    {
      key: 'period',
      label: 'Rental Period',
      render: (request) => (
        <span>
          {formatRentalPeriod(request.startDate, request.endDate)}
          <div className="small-text muted-text">{request.durationDays} Days</div>
        </span>
      ),
    },
    { key: 'rentalCost', label: 'Cost', render: (request) => formatCurrency(request.rentalCost) },
    { key: 'status', label: 'Status', render: (request) => <StatusBadge status={request.status} /> },
    { key: 'actions', label: 'Actions', render: renderActions },
  ];

  const filteredRequests = requestList.filter((request) => requestMatchesFilters(request, filterValues));

  let decisionTitle = '';
  if (decision) {
    decisionTitle = (decision.approve ? 'Approve' : 'Reject') + ' Rental Request — ' + decision.request.requestId;
  }

  return (
    <>
      <div className="callout callout-info">
        <span>
          <strong>Hospital-Scoped Rental Approvals:</strong> Showing ONLY external rental requests for equipment owned by your
          hospital. Approving creates the rental contract and sends it to Logistics for delivery (no Centralized Inventory
          approval required).
        </span>
      </div>

      <div className="kpi-grid">
        <StatCard label="Total Requests" value={requestList.length} accent="navy" />
        <StatCard label="Pending Decision" value={countByStatus(requestList, RENTAL_REQUEST_STATUSES.PENDING)} accent="amber" />
        <StatCard label="Approved" value={countByStatus(requestList, RENTAL_REQUEST_STATUSES.APPROVED)} accent="green" />
        <StatCard label="Rejected / Cancelled" accent="slate"
          value={countByStatus(requestList, RENTAL_REQUEST_STATUSES.REJECTED) + countByStatus(requestList, RENTAL_REQUEST_STATUSES.CANCELLED)} />
      </div>

      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Rental Request Records ({filteredRequests.length})</h2>
            <p className="card-subtitle">Review and approve external rental requests for your hospital&apos;s equipment</p>
          </div>
        </div>
        <FilterBar fields={buildFilterFields(requestList)} values={filterValues} onChange={handleFilterChange} />

        {isLoading && <Loader text="Loading rental requests..." />}
        {loadError && (
          <div className="card-body">
            <ErrorMessage message={loadError} onRetry={loadRequests} />
          </div>
        )}
        {!isLoading && !loadError && (
          <DataTable columns={columns} rows={filteredRequests} rowKey="requestId" emptyText="No rental requests match your filters." />
        )}
      </div>

      {decision && (
        <Modal title={decisionTitle} isOpen onClose={() => setDecision(null)}>
          <RentalDecisionForm request={decision.request} approve={decision.approve}
            onSaved={handleDecisionSaved} onCancel={() => setDecision(null)} />
        </Modal>
      )}

      {requestToView && (
        <Modal title={'Rental Request ' + requestToView.requestId} isOpen onClose={() => setRequestToView(null)}>
          <RentalRequestSummary request={requestToView} />
        </Modal>
      )}
    </>
  );
}

export default HospitalRentalRequestsPage;
