import { useEffect, useState } from 'react';
import DataTable from '../../components/common/DataTable';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import * as supportTicketService from '../../services/supportTicketService';
import { formatDateTime, formatText } from '../../utils/format';

// The server sends only the renter's own tickets; here we keep the ones of this rental.
function filterTicketsOfRental(ticketList, rentalId) {
  return ticketList.filter((ticket) => ticket.rentalId === rentalId);
}

const COLUMNS = [
  { key: 'ticketId', label: 'Ticket ID', render: (ticket) => <strong className="mono">{ticket.ticketId}</strong> },
  {
    key: 'subject',
    label: 'Problem',
    render: (ticket) => (
      <span>
        <strong>{ticket.subject}</strong>
        <div className="small-text muted-text">
          <span className="mono">{formatText(ticket.deliveryId)}</span> · {formatDateTime(ticket.createdAt)}
        </div>
      </span>
    ),
  },
  { key: 'category', label: 'Category', render: (ticket) => <StatusBadge status={ticket.category} /> },
  { key: 'priority', label: 'Priority', render: (ticket) => <StatusBadge status={ticket.priority} /> },
  { key: 'status', label: 'Status', render: (ticket) => <StatusBadge status={ticket.status} /> },
  {
    key: 'resolutionNotes',
    label: 'Resolution',
    render: (ticket) => <span className="small-text">{formatText(ticket.resolutionNotes)}</span>,
  },
];

/**
 * "Support tickets" card on the renter's Rental Details page: the delivery problems the renter reported for this
 * rental, with their status and the logistics team's resolution notes.
 *
 * Props:
 *   rentalId  -> the rental shown on the page
 *   reloadKey -> changes after a new ticket is raised, so the list loads again
 */
function RentalSupportTickets({ rentalId, reloadKey }) {
  const [ticketList, setTicketList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  useEffect(() => {
    loadTickets(rentalId);
  }, [rentalId, reloadKey]);

  async function loadTickets(idToLoad) {
    try {
      setIsLoading(true);
      setLoadError('');
      const tickets = await supportTicketService.getSupportTickets();
      setTicketList(filterTicketsOfRental(tickets, idToLoad));
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  return (
    <div className="card">
      <div className="card-header">
        <div>
          <h2 className="card-title">Support Tickets ({ticketList.length})</h2>
          <p className="card-subtitle">Delivery and pickup problems you reported to the logistics team</p>
        </div>
      </div>
      {isLoading && ticketList.length === 0 && <Loader text="Loading support tickets..." />}
      {loadError && (
        <div className="card-body">
          <ErrorMessage message={loadError} onRetry={() => loadTickets(rentalId)} />
        </div>
      )}
      {!loadError && !isLoading && (
        <DataTable columns={COLUMNS} rows={ticketList} rowKey="ticketId" emptyText="No support tickets for this rental." />
      )}
    </div>
  );
}

export default RentalSupportTickets;
