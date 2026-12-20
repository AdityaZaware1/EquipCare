import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import DataTable from '../../components/common/DataTable';
import FilterBar from '../../components/common/FilterBar';
import Modal from '../../components/common/Modal';
import StatCard from '../../components/common/StatCard';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import RequestReviewPanel from './RequestReviewPanel';
import * as requestService from '../../services/requestService';
import { useHospitals } from '../../hooks/useHospitals';
import { useToast } from '../../hooks/useToast';
import {
  CRITICAL_PRIORITIES,
  OPEN_REQUEST_STATUSES,
  REQUEST_PRIORITY_OPTIONS,
  REQUEST_STATUSES,
  REQUEST_STATUS_OPTIONS,
  SHARING_QUERY_PARAMS,
} from '../../constants/sharing';
import { getStatusLabel } from '../../constants/statuses';
import { formatDate } from '../../utils/format';
import { getLocationCode, getLocationName } from '../../utils/lookups';
import './InventoryRequestsPage.css';

// Names of the filters in the FilterBar.
const FILTER_NAMES = {
  STATUS: 'status',
  PRIORITY: 'priority',
  HOSPITAL: 'hospitalId',
};

// [ 'PENDING', ... ] -> [ { value: 'PENDING', label: 'Pending' }, ... ] for a dropdown.
function toLabelledOptions(values) {
  return values.map((value) => ({ value, label: getStatusLabel(value) }));
}

function countByStatus(requestList, status) {
  return requestList.filter((request) => request.status === status).length;
}

// Open requests with URGENT or HIGH priority.
function countCriticalOpen(requestList) {
  return requestList.filter(
    (request) => CRITICAL_PRIORITIES.includes(request.priority) && OPEN_REQUEST_STATUSES.includes(request.status),
  ).length;
}

// Keeps only the requests that match every chosen filter (empty filter = no limit).
function applyFilters(requestList, filterValues) {
  return requestList.filter((request) => {
    if (filterValues[FILTER_NAMES.STATUS] && request.status !== filterValues[FILTER_NAMES.STATUS]) {
      return false;
    }
    if (filterValues[FILTER_NAMES.PRIORITY] && request.priority !== filterValues[FILTER_NAMES.PRIORITY]) {
      return false;
    }
    if (filterValues[FILTER_NAMES.HOSPITAL] && request.hospitalId !== filterValues[FILTER_NAMES.HOSPITAL]) {
      return false;
    }
    return true;
  });
}

/**
 * All Equipment Requests ("/inventory/requests"), ported from EquipCare_Updated/inventory-manager/requests.*
 * The inventory manager reviews hospital requests, runs the automatic eligible-stock search,
 * and allocates real asset IDs (which creates allocations and logistics transfer orders on the server).
 *
 * URL options:
 *   ?status=PENDING          -> pre-selects the status filter (used by dashboard links)
 *   ?requestId=REQ-000001    -> opens the Review & Match window for that request (used by notifications)
 */
function InventoryRequestsPage() {
  const { showToast } = useToast();
  const { hospitalList } = useHospitals();
  const [searchParams, setSearchParams] = useSearchParams();

  const [requestList, setRequestList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [filterValues, setFilterValues] = useState({
    [FILTER_NAMES.STATUS]: searchParams.get(SHARING_QUERY_PARAMS.STATUS) || '',
    [FILTER_NAMES.PRIORITY]: '',
    [FILTER_NAMES.HOSPITAL]: '',
  });

  // The Review & Match window is open while the URL has ?requestId=...
  const reviewRequestId = searchParams.get(SHARING_QUERY_PARAMS.REQUEST_ID);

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

  function handleFilterChange(fieldName, value) {
    setFilterValues({ ...filterValues, [fieldName]: value });
  }

  function openReview(requestId) {
    const newParams = new URLSearchParams(searchParams);
    newParams.set(SHARING_QUERY_PARAMS.REQUEST_ID, requestId);
    setSearchParams(newParams);
  }

  function closeReview() {
    const newParams = new URLSearchParams(searchParams);
    newParams.delete(SHARING_QUERY_PARAMS.REQUEST_ID);
    setSearchParams(newParams, { replace: true });
  }

  function handleDecided(successText) {
    closeReview();
    showToast(successText);
    loadRequests();
  }

  const hospitalOptions = hospitalList.map((hospital) => ({ value: hospital.hospitalId, label: hospital.hospitalName }));

  const filterFields = [
    { name: FILTER_NAMES.STATUS, label: 'Status', type: 'select', allLabel: 'All Statuses', options: toLabelledOptions(REQUEST_STATUS_OPTIONS) },
    { name: FILTER_NAMES.PRIORITY, label: 'Priority', type: 'select', allLabel: 'All Priorities', options: toLabelledOptions(REQUEST_PRIORITY_OPTIONS) },
    { name: FILTER_NAMES.HOSPITAL, label: 'Hospital', type: 'select', allLabel: 'All Hospitals', options: hospitalOptions },
  ];

  const columns = [
    {
      key: 'requestId',
      label: 'Request ID',
      render: (request) => <strong className="mono">{request.requestId}</strong>,
    },
    {
      key: 'hospitalId',
      label: 'Hospital',
      render: (request) => (
        <span>
          <strong>{getLocationName(hospitalList, request.hospitalId)}</strong>
          <div className="small-text muted-text">{getLocationCode(hospitalList, request.hospitalId)}</div>
        </span>
      ),
    },
    {
      key: 'equipmentName',
      label: 'Requested Equipment',
      render: (request) => (
        <span>
          {request.equipmentName}
          <div className="small-text muted-text">{request.categoryName}</div>
        </span>
      ),
    },
    { key: 'fulfilled', label: 'Fulfilled / Req', render: (request) => <strong>{request.fulfilledQuantity} / {request.quantity}</strong> },
    { key: 'priority', label: 'Priority', render: (request) => <StatusBadge status={request.priority} /> },
    { key: 'requiredBy', label: 'Required Date', render: (request) => formatDate(request.requiredBy) },
    { key: 'createdAt', label: 'Request Date', render: (request) => formatDate(request.createdAt) },
    { key: 'status', label: 'Status', render: (request) => <StatusBadge status={request.status} /> },
    {
      key: 'actions',
      label: 'Action',
      render: (request) => (
        <div className="table-actions">
          <button type="button" className="btn btn-primary btn-xs" onClick={() => openReview(request.requestId)}>
            Review &amp; Match
          </button>
        </div>
      ),
    },
  ];

  const filteredRequests = applyFilters(requestList, filterValues);

  return (
    <>
      <div className="kpi-grid">
        <StatCard label="Total Requests" value={requestList.length} accent="navy" />
        <StatCard label="Pending Review" value={countByStatus(requestList, REQUEST_STATUSES.PENDING)} accent="amber"
          onClick={() => handleFilterChange(FILTER_NAMES.STATUS, REQUEST_STATUSES.PENDING)} />
        <StatCard label="Critical / Urgent" value={countCriticalOpen(requestList)} foot="Open URGENT or HIGH" accent="red" />
        <StatCard label="Partially Fulfilled" value={countByStatus(requestList, REQUEST_STATUSES.PARTIALLY_APPROVED)} accent="teal"
          onClick={() => handleFilterChange(FILTER_NAMES.STATUS, REQUEST_STATUSES.PARTIALLY_APPROVED)} />
        <StatCard label="Approved" value={countByStatus(requestList, REQUEST_STATUSES.APPROVED)} accent="green"
          onClick={() => handleFilterChange(FILTER_NAMES.STATUS, REQUEST_STATUSES.APPROVED)} />
        <StatCard label="Rejected" value={countByStatus(requestList, REQUEST_STATUSES.REJECTED)} accent="slate"
          onClick={() => handleFilterChange(FILTER_NAMES.STATUS, REQUEST_STATUSES.REJECTED)} />
      </div>

      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Hospital Equipment Requests ({filteredRequests.length})</h2>
            <p className="card-subtitle">Review incoming hospital requests, run automatic inventory search, and allocate Asset IDs</p>
          </div>
        </div>

        <FilterBar fields={filterFields} values={filterValues} onChange={handleFilterChange} />

        {isLoading && <Loader text="Loading requests..." />}
        {loadError && (
          <div className="card-body">
            <ErrorMessage message={loadError} onRetry={loadRequests} />
          </div>
        )}
        {!isLoading && !loadError && (
          <DataTable columns={columns} rows={filteredRequests} rowKey="requestId" emptyText="No requests match your filters." />
        )}
      </div>

      {reviewRequestId && (
        <Modal title={'Request Review & Auto-Match — ' + reviewRequestId} isOpen onClose={closeReview}>
          <RequestReviewPanel key={reviewRequestId} requestId={reviewRequestId} hospitalList={hospitalList} onDecided={handleDecided} />
        </Modal>
      )}
    </>
  );
}

export default InventoryRequestsPage;
