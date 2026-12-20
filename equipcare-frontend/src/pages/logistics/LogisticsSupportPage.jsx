import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import DataTable from '../../components/common/DataTable';
import FilterBar from '../../components/common/FilterBar';
import Modal from '../../components/common/Modal';
import StatCard from '../../components/common/StatCard';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import SupportTicketForm from '../../components/domain/SupportTicketForm';
import ResolveSupportTicketForm from './ResolveSupportTicketForm';
import SupportTicketDrawer from './SupportTicketDrawer';
import * as deliveryService from '../../services/deliveryService';
import * as supportTicketService from '../../services/supportTicketService';
import { useHospitals } from '../../hooks/useHospitals';
import { useToast } from '../../hooks/useToast';
import {
  DEFAULT_SUPPORT_CATEGORY,
  SUPPORT_CATEGORY_OPTIONS,
  SUPPORT_PRIORITY_OPTIONS,
  SUPPORT_STATUS_OPTIONS,
  SUPPORT_TICKET_QUERY_PARAM,
} from '../../constants/support';
import { getStatusLabel } from '../../constants/statuses';
import { TOAST_TYPES } from '../../constants/uiSettings';
import { formatDateTime, formatText } from '../../utils/format';

const EMPTY_FILTERS = { search: '', status: '', priority: '', category: '' };

const FILTER_FIELDS = [
  { name: 'search', label: 'Search', type: 'search', placeholder: 'Ticket ID, delivery, equipment or subject...' },
  { name: 'status', label: 'Status', type: 'select', allLabel: 'All Statuses', options: SUPPORT_STATUS_OPTIONS },
  { name: 'priority', label: 'Priority', type: 'select', allLabel: 'All Priorities', options: SUPPORT_PRIORITY_OPTIONS },
  { name: 'category', label: 'Category', type: 'select', allLabel: 'All Categories', options: SUPPORT_CATEGORY_OPTIONS },
];

const EMPTY_SUMMARY = { open: 0, inProgress: 0, resolved: 0, urgentOpen: 0 };

// The search box is checked in the browser; status, priority and category are sent to the server.
function ticketMatchesSearch(ticket, searchText) {
  const cleanSearch = searchText.trim().toLowerCase();
  if (cleanSearch === '') {
    return true;
  }
  const searchableText = [ticket.ticketId, ticket.deliveryId, ticket.rentalId, ticket.equipmentName, ticket.subject, ticket.raisedByName]
    .join(' ')
    .toLowerCase();
  return searchableText.includes(cleanSearch);
}

// "DLV-000002 · Ventilator (Delivery)" for the delivery dropdown of the New Ticket form.
function buildDeliveryOptions(deliveryList) {
  return deliveryList.map((delivery) => ({
    value: delivery.deliveryId,
    label: delivery.deliveryId + ' · ' + formatText(delivery.equipmentName) + ' (' + getStatusLabel(delivery.stage) + ')',
  }));
}

/**
 * Support Tickets ("/logistics/support"), ported from EquipCare_Updated/logistics-team/support-tickets.html.
 * Tickets are raised by logistics staff, by renters (about their delivery) and by the hourly overdue-delivery job.
 * New compared to the prototype: summary cards, filters, a details drawer, "Start" (assigns the ticket to you),
 * "Resolve" with required notes (the renter is notified) and "New Ticket". ?ticket=ST-... opens that ticket's drawer.
 */
function LogisticsSupportPage() {
  const { showToast } = useToast();
  const { hospitalList } = useHospitals();
  const [searchParams, setSearchParams] = useSearchParams();

  const [ticketList, setTicketList] = useState([]);
  const [summary, setSummary] = useState(EMPTY_SUMMARY);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [filterValues, setFilterValues] = useState(EMPTY_FILTERS);

  const [ticketToResolve, setTicketToResolve] = useState(null);
  const [isNewTicketOpen, setIsNewTicketOpen] = useState(false);
  const [deliveryOptions, setDeliveryOptions] = useState([]);
  const [startingTicketId, setStartingTicketId] = useState(null);
  const [drawerReloadKey, setDrawerReloadKey] = useState(0);

  const selectedTicketId = searchParams.get(SUPPORT_TICKET_QUERY_PARAM);
  const { status, priority, category } = filterValues;

  useEffect(() => {
    loadTickets({ status, priority, category });
  }, [status, priority, category]);

  async function loadTickets(serverFilters) {
    try {
      setIsLoading(true);
      setLoadError('');
      const [tickets, loadedSummary] = await Promise.all([
        supportTicketService.getSupportTickets(serverFilters),
        supportTicketService.getSupportSummary(),
      ]);
      setTicketList(tickets);
      setSummary(loadedSummary);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function reloadAll() {
    loadTickets({ status, priority, category });
    setDrawerReloadKey(drawerReloadKey + 1);
  }

  function handleFilterChange(fieldName, newValue) {
    setFilterValues({ ...filterValues, [fieldName]: newValue });
  }

  function openDrawer(ticketId) {
    setSearchParams({ [SUPPORT_TICKET_QUERY_PARAM]: ticketId });
  }

  function closeDrawer() {
    setSearchParams({});
  }

  async function handleStart(ticket) {
    try {
      setStartingTicketId(ticket.ticketId);
      const updatedTicket = await supportTicketService.startSupportTicket(ticket.ticketId);
      showToast('Ticket ' + updatedTicket.ticketId + ' is now In Progress and assigned to you.');
      reloadAll();
    } catch (error) {
      showToast(error.message, TOAST_TYPES.ERROR);
    } finally {
      setStartingTicketId(null);
    }
  }

  function handleResolved(updatedTicket) {
    setTicketToResolve(null);
    showToast('Support ticket ' + updatedTicket.ticketId + ' resolved.');
    reloadAll();
  }

  // The delivery list is loaded when the form opens. If it fails, the ticket can still be raised without a delivery.
  async function openNewTicket() {
    setIsNewTicketOpen(true);
    try {
      const deliveries = await deliveryService.getDeliveries();
      setDeliveryOptions(buildDeliveryOptions(deliveries));
    } catch (error) {
      showToast('Could not load the delivery list: ' + error.message, TOAST_TYPES.WARN);
    }
  }

  function handleCreated(createdTicket) {
    setIsNewTicketOpen(false);
    showToast('Support ticket ' + createdTicket.ticketId + ' created.');
    reloadAll();
  }

  function renderActions(ticket) {
    const isStarting = startingTicketId === ticket.ticketId;
    return (
      <div className="table-actions">
        <button type="button" className="btn btn-secondary btn-xs" onClick={() => openDrawer(ticket.ticketId)}>Details</button>
        {ticket.canStart && (
          <button type="button" className="btn btn-secondary btn-xs" disabled={isStarting} onClick={() => handleStart(ticket)}>Start</button>
        )}
        {ticket.canResolve && (
          <button type="button" className="btn btn-primary btn-xs" onClick={() => setTicketToResolve(ticket)}>Resolve</button>
        )}
      </div>
    );
  }

  const columns = [
    { key: 'ticketId', label: 'Ticket ID', render: (ticket) => <strong className="mono">{ticket.ticketId}</strong> },
    {
      key: 'delivery',
      label: 'Delivery / Equipment',
      render: (ticket) => (
        <span>
          <span className="mono">{formatText(ticket.deliveryId)}</span>
          <div className="small-text muted-text">{formatText(ticket.equipmentName)}</div>
        </span>
      ),
    },
    { key: 'subject', label: 'Subject', render: (ticket) => <span className="small-text">{ticket.subject}</span> },
    { key: 'category', label: 'Category', render: (ticket) => <StatusBadge status={ticket.category} /> },
    { key: 'priority', label: 'Priority', render: (ticket) => <StatusBadge status={ticket.priority} /> },
    { key: 'status', label: 'Status', render: (ticket) => <StatusBadge status={ticket.status} /> },
    { key: 'source', label: 'Source', render: (ticket) => <StatusBadge status={ticket.source} /> },
    {
      key: 'raised',
      label: 'Raised',
      render: (ticket) => (
        <span className="small-text">
          {formatDateTime(ticket.createdAt)}
          <div className="muted-text">{formatText(ticket.raisedByName)}</div>
        </span>
      ),
    },
    { key: 'actions', label: 'Action', render: renderActions },
  ];

  const filteredTickets = ticketList.filter((ticket) => ticketMatchesSearch(ticket, filterValues.search));
  // Show the spinner only on the first load; later reloads keep the table on screen.
  const isFirstLoad = isLoading && ticketList.length === 0;

  return (
    <>
      <div className="kpi-grid">
        <StatCard label="Open Tickets" value={summary.open} foot="Waiting for logistics" accent="red" />
        <StatCard label="In Progress" value={summary.inProgress} foot="Being worked on" accent="amber" />
        <StatCard label="Resolved" value={summary.resolved} foot="Closed with notes" accent="green" />
        <StatCard label="Urgent Open" value={summary.urgentOpen} foot="Urgent and not resolved" accent="navy" />
      </div>

      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Transit &amp; Handover Support Tickets ({filteredTickets.length})</h2>
            <p className="card-subtitle">Resolve loading dock delays, transit exceptions and OTP issues</p>
          </div>
          <button type="button" className="btn btn-primary btn-sm" onClick={openNewTicket}>+ New Ticket</button>
        </div>
        <FilterBar fields={FILTER_FIELDS} values={filterValues} onChange={handleFilterChange} />

        {isFirstLoad && <Loader text="Loading support tickets..." />}
        {loadError && (
          <div className="card-body">
            <ErrorMessage message={loadError} onRetry={() => loadTickets({ status, priority, category })} />
          </div>
        )}
        {!loadError && !isFirstLoad && (
          <DataTable columns={columns} rows={filteredTickets} rowKey="ticketId" emptyText="No support tickets found." />
        )}
      </div>

      <SupportTicketDrawer ticketId={selectedTicketId} hospitalList={hospitalList} reloadKey={drawerReloadKey}
        isBusy={Boolean(startingTicketId)} onStart={handleStart} onResolve={setTicketToResolve} onClose={closeDrawer} />

      {ticketToResolve && (
        <Modal title={'Resolve Support Ticket — ' + ticketToResolve.ticketId} isOpen onClose={() => setTicketToResolve(null)}>
          <ResolveSupportTicketForm ticket={ticketToResolve} onSaved={handleResolved} onCancel={() => setTicketToResolve(null)} />
        </Modal>
      )}

      {isNewTicketOpen && (
        <Modal title="New Support Ticket" isOpen onClose={() => setIsNewTicketOpen(false)}>
          <SupportTicketForm
            introText="Record a transit or handover problem. Link it to a delivery so the equipment, hospital and renter are filled in automatically."
            deliveryOptions={deliveryOptions}
            noDeliveryLabel="No specific delivery"
            priorityOptions={SUPPORT_PRIORITY_OPTIONS}
            defaultCategory={DEFAULT_SUPPORT_CATEGORY}
            submitLabel="Create Ticket"
            onSaved={handleCreated}
            onCancel={() => setIsNewTicketOpen(false)}
          />
        </Modal>
      )}
    </>
  );
}

export default LogisticsSupportPage;
