import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import DataTable from '../../components/common/DataTable';
import FilterBar from '../../components/common/FilterBar';
import Modal from '../../components/common/Modal';
import StarRating from '../../components/common/StarRating';
import StatusBadge from '../../components/common/StatusBadge';
import Tabs from '../../components/common/Tabs';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import TicketDetailsModal from '../../components/domain/TicketDetailsModal';
import { buildTicketColumns } from '../../components/domain/ticketColumns';
import TicketFeedbackForm from './TicketFeedbackForm';
import * as maintenanceService from '../../services/maintenanceService';
import * as sanitizationService from '../../services/sanitizationService';
import { useHospitals } from '../../hooks/useHospitals';
import { useToast } from '../../hooks/useToast';
import { RENTER_PATHS } from '../../constants/menus';
import { SANITIZATION_REQUEST_STATUSES, TICKET_STATUSES } from '../../constants/maintenance';
import { getStatusLabel } from '../../constants/statuses';
import { formatDate, formatText } from '../../utils/format';
import { getLocationName } from '../../utils/lookups';

const TABS = {
  TICKETS: 'tickets',
  SANITIZATION: 'sanitization',
};

// Statuses of both tickets (OPEN, IN_PROGRESS, COMPLETED) and sanitization requests (PENDING, COMPLETED).
const STATUS_FILTER_VALUES = [
  TICKET_STATUSES.OPEN,
  TICKET_STATUSES.IN_PROGRESS,
  SANITIZATION_REQUEST_STATUSES.PENDING,
  TICKET_STATUSES.COMPLETED,
];

const FILTER_FIELDS = [
  { name: 'search', label: 'Search', type: 'search', placeholder: 'Search ID, equipment, issue or rental...' },
  {
    name: 'status',
    label: 'Status',
    type: 'select',
    allLabel: 'All Statuses',
    options: STATUS_FILTER_VALUES.map((status) => ({ value: status, label: getStatusLabel(status) })),
  },
];

// True when the row passes the filter bar. "idField" is ticketId or requestId; "textField" is issue or reason.
function rowMatchesFilters(row, filterValues, idField, textField) {
  if (filterValues.status && row.status !== filterValues.status) {
    return false;
  }
  const cleanSearch = filterValues.search.trim().toLowerCase();
  if (cleanSearch === '') {
    return true;
  }
  const searchableText = [row[idField], row.equipmentName, row.assetId, row[textField], row.rentalId].join(' ').toLowerCase();
  return searchableText.includes(cleanSearch);
}

/**
 * Maintenance Tickets ("/renter/tickets"), ported from EquipCare_Updated/external-renter/maintenance-history.html.
 * The renter's own maintenance tickets (with a 1–5 star feedback on completed ones) and sanitization requests.
 * The server only returns what this renter raised. New tickets are raised from a rental (My Rental History).
 */
function RenterTicketsPage() {
  const { showToast } = useToast();
  const { hospitalList } = useHospitals();

  const [activeTab, setActiveTab] = useState(TABS.TICKETS);
  const [ticketList, setTicketList] = useState([]);
  const [requestList, setRequestList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [filterValues, setFilterValues] = useState({ search: '', status: '' });

  const [ticketToView, setTicketToView] = useState(null);
  const [ticketToRate, setTicketToRate] = useState(null);

  useEffect(() => {
    loadAll();
  }, []);

  async function loadAll() {
    try {
      setIsLoading(true);
      setLoadError('');
      const [tickets, requests] = await Promise.all([
        maintenanceService.getTickets(),
        sanitizationService.getSanitizationRequests(),
      ]);
      setTicketList(tickets);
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

  function handleFeedbackSaved(updatedTicket) {
    setTicketToRate(null);
    showToast('Feedback submitted for ' + updatedTicket.ticketId + '.');
    loadAll();
  }

  function renderTicketActions(ticket) {
    const isCompleted = ticket.status === TICKET_STATUSES.COMPLETED;
    return (
      <div className="table-actions">
        <button type="button" className="btn btn-secondary btn-xs" onClick={() => setTicketToView(ticket)}>View Details</button>
        <button type="button" className={isCompleted ? 'btn btn-primary btn-xs' : 'btn btn-secondary btn-xs'} disabled={!isCompleted}
          onClick={() => setTicketToRate(ticket)}>
          {isCompleted ? 'Feedback' : 'Pending'}
        </button>
      </div>
    );
  }

  // The shared ticket columns plus a "Rating" column before the actions (as in the prototype).
  function buildRenterTicketColumns() {
    const columns = buildTicketColumns(hospitalList, renderTicketActions);
    const ratingColumn = { key: 'rating', label: 'Rating', render: (ticket) => <StarRating rating={ticket.rating} /> };
    columns.splice(columns.length - 1, 0, ratingColumn);
    return columns;
  }

  const requestColumns = [
    { key: 'requestId', label: 'Request ID', render: (request) => <strong className="mono">{request.requestId}</strong> },
    {
      key: 'equipment',
      label: 'Equipment',
      render: (request) => (
        <span>
          <strong>{formatText(request.equipmentName)}</strong>
          <div className="mono small-text muted-text">{request.assetId}</div>
        </span>
      ),
    },
    { key: 'hospital', label: 'Hospital / Facility', render: (request) => getLocationName(hospitalList, request.hospitalId) },
    { key: 'rentalId', label: 'Rental', render: (request) => <span className="mono small-text">{formatText(request.rentalId)}</span> },
    { key: 'createdAt', label: 'Requested On', render: (request) => formatDate(request.createdAt) },
    { key: 'preferredDate', label: 'Preferred Date', render: (request) => formatDate(request.preferredDate) },
    { key: 'reason', label: 'Reason', render: (request) => <span className="small-text">{formatText(request.reason)}</span> },
    { key: 'status', label: 'Status', render: (request) => <StatusBadge status={request.status} /> },
    { key: 'certificateNo', label: 'Certificate', render: (request) => <span className="mono small-text">{formatText(request.certificateNo)}</span> },
  ];

  const filteredTickets = ticketList.filter((ticket) => rowMatchesFilters(ticket, filterValues, 'ticketId', 'issue'));
  const filteredRequests = requestList.filter((request) => rowMatchesFilters(request, filterValues, 'requestId', 'reason'));

  const tabList = [
    { key: TABS.TICKETS, label: 'Maintenance Tickets (' + filteredTickets.length + ')' },
    { key: TABS.SANITIZATION, label: 'Sanitization Requests (' + filteredRequests.length + ')' },
  ];

  function renderTable() {
    if (activeTab === TABS.TICKETS) {
      return (
        <DataTable columns={buildRenterTicketColumns()} rows={filteredTickets} rowKey="ticketId"
          emptyText="No maintenance tickets found." />
      );
    }
    return (
      <DataTable columns={requestColumns} rows={filteredRequests} rowKey="requestId" emptyText="No sanitization requests found." />
    );
  }

  return (
    <>
      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Maintenance Tickets &amp; Feedback</h2>
            <p className="card-subtitle">Track maintenance tickets, inspect hospital &amp; stakeholder attribution, and rate completed services</p>
          </div>
          <Link to={RENTER_PATHS.RENTALS} className="btn btn-primary btn-sm">+ Raise Maintenance Ticket</Link>
        </div>
        <Tabs tabList={tabList} activeKey={activeTab} onChange={setActiveTab} />
        <FilterBar fields={FILTER_FIELDS} values={filterValues} onChange={handleFilterChange} />

        {isLoading && <Loader text="Loading your tickets..." />}
        {loadError && (
          <div className="card-body">
            <ErrorMessage message={loadError} onRetry={loadAll} />
          </div>
        )}
        {!isLoading && !loadError && renderTable()}
      </div>

      <TicketDetailsModal ticket={ticketToView} hospitalList={hospitalList} onClose={() => setTicketToView(null)} />

      {ticketToRate && (
        <Modal title={'Service Feedback — ' + ticketToRate.ticketId + ' (' + formatText(ticketToRate.equipmentName) + ')'} isOpen
          onClose={() => setTicketToRate(null)}>
          <TicketFeedbackForm ticket={ticketToRate} onSaved={handleFeedbackSaved} onCancel={() => setTicketToRate(null)} />
        </Modal>
      )}
    </>
  );
}

export default RenterTicketsPage;
