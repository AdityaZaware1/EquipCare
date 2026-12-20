import { useEffect, useState } from 'react';
import DataTable from '../../components/common/DataTable';
import ErrorMessage from '../../components/common/ErrorMessage';
import Loader from '../../components/common/Loader';
import TicketDetailsModal from '../../components/domain/TicketDetailsModal';
import { buildTicketColumns } from '../../components/domain/ticketColumns';
import * as maintenanceService from '../../services/maintenanceService';
import { DASHBOARD_RECENT_ROWS } from '../../constants/uiSettings';

/**
 * "Maintenance Tickets & Service Attribution" card on the Hospital Dashboard (ported from hospital-manager/dashboard.js).
 * Loads its own data (GET /api/maintenance/tickets; the server returns only this hospital's tickets),
 * so the rest of the dashboard still works when maintenance-service is not running.
 *
 * Props: hospitalList
 */
function HospitalTicketsCard({ hospitalList }) {
  const [ticketList, setTicketList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [selectedTicket, setSelectedTicket] = useState(null);

  useEffect(() => {
    loadTickets();
  }, []);

  async function loadTickets() {
    try {
      setIsLoading(true);
      setLoadError('');
      const tickets = await maintenanceService.getTickets();
      setTicketList(tickets);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  const columns = buildTicketColumns(hospitalList, (ticket) => (
    <button type="button" className="btn btn-secondary btn-xs" onClick={() => setSelectedTicket(ticket)}>View Details</button>
  ));

  return (
    <div className="card">
      <div className="card-header">
        <div>
          <h2 className="card-title">Maintenance Tickets &amp; Service Attribution ({ticketList.length})</h2>
          <p className="card-subtitle">Raise a ticket from &ldquo;My Hospital Inventory&rdquo; for any faulty unit</p>
        </div>
      </div>
      {isLoading && <Loader text="Loading maintenance tickets..." />}
      {loadError && (
        <div className="card-body">
          <ErrorMessage message={loadError} onRetry={loadTickets} />
        </div>
      )}
      {!isLoading && !loadError && (
        <DataTable columns={columns} rows={ticketList} rowKey="ticketId" pageSize={DASHBOARD_RECENT_ROWS}
          emptyText="No maintenance tickets recorded." />
      )}
      <TicketDetailsModal ticket={selectedTicket} hospitalList={hospitalList} onClose={() => setSelectedTicket(null)} />
    </div>
  );
}

export default HospitalTicketsCard;
