import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import DataTable from '../../components/common/DataTable';
import FilterBar from '../../components/common/FilterBar';
import Modal from '../../components/common/Modal';
import ReasonForm from '../../components/common/ReasonForm';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import { buildRenterRequestColumns } from './renterRequestColumns';
import * as rentalRequestService from '../../services/rentalRequestService';
import { useToast } from '../../hooks/useToast';
import { buildRentalRequestPath } from '../../constants/menus';
import { CANCELLABLE_RENTAL_REQUEST_STATUSES, RENTAL_REQUEST_STATUS_OPTIONS } from '../../constants/rental';
import { getStatusLabel } from '../../constants/statuses';
import { textOrNull } from '../../utils/formValues';

const EMPTY_FILTERS = { search: '', status: '' };

const FILTER_FIELDS = [
  { name: 'search', label: 'Search', type: 'search', placeholder: 'Request ID / equipment / hospital...' },
  {
    name: 'status',
    label: 'Status',
    type: 'select',
    allLabel: 'All Statuses',
    options: RENTAL_REQUEST_STATUS_OPTIONS.map((status) => ({ value: status, label: getStatusLabel(status) })),
  },
];

// True when the search text appears in the request id, equipment name or hospital name.
function requestMatchesSearch(request, searchText) {
  const cleanSearch = searchText.trim().toLowerCase();
  if (cleanSearch === '') {
    return true;
  }
  const searchableText = [request.requestId, request.displayName, request.hospitalName].join(' ').toLowerCase();
  return searchableText.includes(cleanSearch);
}

/**
 * My Requests ("/renter/requests"), ported from EquipCare_Updated/external-renter/my-requests.html.
 * The renter's own rental requests (the server only returns those), with filters and "Cancel" for pending ones.
 */
function RenterRequestsPage() {
  const { showToast } = useToast();

  const [requestList, setRequestList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [filterValues, setFilterValues] = useState(EMPTY_FILTERS);
  const [requestToCancel, setRequestToCancel] = useState(null);

  // The status filter is sent to the server; the search text is applied in the browser.
  useEffect(() => {
    loadRequests(filterValues.status);
  }, [filterValues.status]);

  async function loadRequests(status) {
    try {
      setIsLoading(true);
      setLoadError('');
      const requests = await rentalRequestService.getRentalRequests({ status });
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

  function handleCancelled(cancelledRequest) {
    setRequestToCancel(null);
    showToast('Request ' + cancelledRequest.requestId + ' cancelled and the equipment released.');
    loadRequests(filterValues.status);
  }

  function renderActions(request) {
    return (
      <div className="table-actions">
        <Link to={buildRentalRequestPath(request.requestId)} className="btn btn-secondary btn-xs">View Details</Link>
        {CANCELLABLE_RENTAL_REQUEST_STATUSES.includes(request.status) && (
          <button type="button" className="btn btn-danger btn-xs" onClick={() => setRequestToCancel(request)}>Cancel</button>
        )}
      </div>
    );
  }

  const filteredRequests = requestList.filter((request) => requestMatchesSearch(request, filterValues.search));

  return (
    <>
      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Rental Request Records ({filteredRequests.length})</h2>
            <p className="card-subtitle">Requests are sent directly to each equipment&apos;s owning Hospital Manager</p>
          </div>
        </div>
        <FilterBar fields={FILTER_FIELDS} values={filterValues} onChange={handleFilterChange} />

        {isLoading && <Loader text="Loading your requests..." />}
        {loadError && (
          <div className="card-body">
            <ErrorMessage message={loadError} onRetry={() => loadRequests(filterValues.status)} />
          </div>
        )}
        {!isLoading && !loadError && (
          <DataTable columns={buildRenterRequestColumns(renderActions)} rows={filteredRequests} rowKey="requestId"
            emptyText="No rental requests found." />
        )}
      </div>

      {requestToCancel && (
        <Modal title={'Cancel Rental Request — ' + requestToCancel.requestId} isOpen onClose={() => setRequestToCancel(null)}>
          <ReasonForm
            introText={'Cancel your request for ' + requestToCancel.displayName + '? The device is released for other renters.'}
            reasonLabel="Cancellation Reason"
            placeholder="e.g., No longer needed"
            confirmLabel="Cancel Request"
            isReasonRequired={false}
            onConfirm={(reason) => rentalRequestService.cancelRentalRequest(requestToCancel.requestId, textOrNull(reason))}
            onSaved={handleCancelled}
            onCancel={() => setRequestToCancel(null)}
          />
        </Modal>
      )}
    </>
  );
}

export default RenterRequestsPage;
