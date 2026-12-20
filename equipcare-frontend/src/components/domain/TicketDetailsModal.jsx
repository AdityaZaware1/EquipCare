import Modal from '../common/Modal';
import KeyValue from '../common/KeyValue';
import StatusBadge from '../common/StatusBadge';
import { TICKET_STATUSES } from '../../constants/maintenance';
import { getRoleLabel } from '../../constants/roles';
import { formatDate, formatDateTime, formatPhone, formatText } from '../../utils/format';
import { getLocationName } from '../../utils/lookups';

/**
 * Read-only details of one maintenance ticket, ported from the prototype's openMaintenanceTicketModal
 * (EquipCare_Updated/shared/rental-ui.js). Used by the maintenance, readiness and hospital pages.
 *
 * Usage:
 *   <TicketDetailsModal ticket={selectedTicket} hospitalList={hospitalList} onClose={() => setSelectedTicket(null)} />
 *
 * Props:
 *   ticket       -> a TicketResponse (null = closed)
 *   hospitalList -> hospitals, to show the hospital name
 *   onClose      -> called when the window is closed
 */
function TicketDetailsModal({ ticket, hospitalList, onClose }) {
  if (!ticket) {
    return null;
  }

  const isCompleted = ticket.status === TICKET_STATUSES.COMPLETED;

  return (
    <Modal title={'Maintenance Ticket — ' + ticket.ticketId} isOpen onClose={onClose}>
      <div className={isCompleted ? 'callout callout-teal' : 'callout callout-warn'}>
        <span>
          <strong>{formatText(ticket.equipmentName)}</strong> (<span className="mono">{ticket.assetId}</span>)
          <span className="small-text"> · Raised by {formatText(ticket.raisedByUserId)} ({getRoleLabel(ticket.raisedByRole)})
            on {formatDate(ticket.createdAt)}</span>
        </span>
        <StatusBadge status={ticket.status} />
      </div>

      <div className="kv-grid">
        <KeyValue label="Hospital / Facility">{getLocationName(hospitalList, ticket.hospitalId)}</KeyValue>
        <KeyValue label="Serial Number"><span className="mono">{formatText(ticket.serialNumber)}</span></KeyValue>
        <KeyValue label="Issue / Reason">{formatText(ticket.issue)}</KeyValue>
        <KeyValue label="Raised Via"><StatusBadge status={ticket.source} /></KeyValue>
        <KeyValue label="Expected Date">{formatDate(ticket.expectedDate)}</KeyValue>
        <KeyValue label="Contact Phone">{formatPhone(ticket.contactPhone)}</KeyValue>
        <KeyValue label="Assigned Technician">{formatText(ticket.assignedTechnicianId)}</KeyValue>
        <KeyValue label="Maintenance Cert #"><span className="mono">{formatText(ticket.certificateNo)}</span></KeyValue>
        <KeyValue label="Certified Condition">
          {ticket.certifiedCondition ? <StatusBadge status={ticket.certifiedCondition} /> : '—'}
        </KeyValue>
        <KeyValue label="Completed At">{formatDateTime(ticket.completedAt)}</KeyValue>
      </div>

      <div className="info-field">
        <div className="info-field-label">Description</div>
        <div className="small-text">{formatText(ticket.description)}</div>
      </div>
    </Modal>
  );
}

export default TicketDetailsModal;
