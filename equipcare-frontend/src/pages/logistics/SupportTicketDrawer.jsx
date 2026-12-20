import { useEffect, useState } from 'react';
import Drawer from '../../components/common/Drawer';
import ErrorMessage from '../../components/common/ErrorMessage';
import KeyValue from '../../components/common/KeyValue';
import Loader from '../../components/common/Loader';
import StatusBadge from '../../components/common/StatusBadge';
import { formatDateTime, formatText } from '../../utils/format';
import { getHospitalName } from '../../utils/lookups';
import * as supportTicketService from '../../services/supportTicketService';

// A ticket without a hospital (for example a general logistics ticket) shows a dash, not "Central Organization".
function getTicketHospitalName(hospitalList, hospitalId) {
  if (!hospitalId) {
    return formatText(hospitalId);
  }
  return getHospitalName(hospitalList, hospitalId);
}

/**
 * Details of one support ticket (slides in from the right). The ticket is loaded by id, so a notification link
 * (/logistics/support?ticket=ST-...) can open it even when the list filters hide it.
 * The action buttons follow the server's canStart / canResolve flags.
 *
 * Props:
 *   ticketId  -> the ticket to show (null = closed)
 *   hospitalList -> from useHospitals, to show the hospital name instead of its id
 *   reloadKey -> changes after an action on the page, so the drawer shows fresh data
 *   onStart(ticket), onResolve(ticket) -> the page runs the action
 *   isBusy    -> true while the page runs an action (buttons disabled)
 *   onClose
 */
function SupportTicketDrawer({ ticketId, hospitalList, reloadKey, onStart, onResolve, isBusy, onClose }) {
  const [ticket, setTicket] = useState(null);
  const [isLoading, setIsLoading] = useState(false);
  const [loadError, setLoadError] = useState('');

  useEffect(() => {
    if (!ticketId) {
      return;
    }
    loadTicket(ticketId);
  }, [ticketId, reloadKey]);

  async function loadTicket(idToLoad) {
    try {
      setIsLoading(true);
      setLoadError('');
      const loadedTicket = await supportTicketService.getSupportTicketById(idToLoad);
      setTicket(loadedTicket);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function renderContent() {
    if (isLoading && (!ticket || ticket.ticketId !== ticketId)) {
      return <Loader text="Loading ticket..." />;
    }
    if (loadError) {
      return <ErrorMessage message={loadError} onRetry={() => loadTicket(ticketId)} />;
    }
    if (!ticket) {
      return null;
    }

    return (
      <>
        <div className="kv-grid">
          <KeyValue label="Status"><StatusBadge status={ticket.status} /></KeyValue>
          <KeyValue label="Priority"><StatusBadge status={ticket.priority} /></KeyValue>
          <KeyValue label="Category"><StatusBadge status={ticket.category} /></KeyValue>
          <KeyValue label="Source"><StatusBadge status={ticket.source} /></KeyValue>
          <KeyValue label="Delivery"><span className="mono">{formatText(ticket.deliveryId)}</span></KeyValue>
          <KeyValue label="Job"><span className="mono">{formatText(ticket.jobId)}</span></KeyValue>
          <KeyValue label="Rental"><span className="mono">{formatText(ticket.rentalId)}</span></KeyValue>
          <KeyValue label="Equipment">{formatText(ticket.equipmentName)}</KeyValue>
          <KeyValue label="Hospital">{getTicketHospitalName(hospitalList, ticket.hospitalId)}</KeyValue>
          <KeyValue label="Renter">{formatText(ticket.renterId)}</KeyValue>
          <KeyValue label="Raised By">{formatText(ticket.raisedByName)}</KeyValue>
          <KeyValue label="Raised At">{formatDateTime(ticket.createdAt)}</KeyValue>
          <KeyValue label="Assigned To">{formatText(ticket.assignedToName)}</KeyValue>
          <KeyValue label="Last Update">{formatDateTime(ticket.updatedAt)}</KeyValue>
        </div>

        <div>
          <div className="kv-label">Subject</div>
          <p><strong>{ticket.subject}</strong></p>
          <div className="kv-label">Description</div>
          <p className="small-text">{formatText(ticket.description)}</p>
        </div>

        {ticket.resolvedAt && (
          <div className="callout callout-teal">
            <span>
              <strong>Resolved</strong> by {formatText(ticket.resolvedBy)} on {formatDateTime(ticket.resolvedAt)}:
              {' '}{formatText(ticket.resolutionNotes)}
            </span>
          </div>
        )}

        {(ticket.canStart || ticket.canResolve) && (
          <div className="form-actions">
            {ticket.canStart && (
              <button type="button" className="btn btn-secondary" disabled={isBusy} onClick={() => onStart(ticket)}>Start Working</button>
            )}
            {ticket.canResolve && (
              <button type="button" className="btn btn-primary" disabled={isBusy} onClick={() => onResolve(ticket)}>Resolve</button>
            )}
          </div>
        )}
      </>
    );
  }

  return (
    <Drawer isOpen={Boolean(ticketId)} kicker="SUPPORT TICKET" title={formatText(ticketId)} onClose={onClose}>
      {renderContent()}
    </Drawer>
  );
}

export default SupportTicketDrawer;
