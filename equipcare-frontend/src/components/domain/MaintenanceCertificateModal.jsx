import Modal from '../common/Modal';
import StatusBadge from '../common/StatusBadge';
import CertificateView from './CertificateView';
import { ASSET_CONDITIONS } from '../../constants/inventory';
import { formatDate, formatText } from '../../utils/format';
import { getLocationName } from '../../utils/lookups';

/**
 * Shows the maintenance certificate of a COMPLETED maintenance ticket (number MCERT-...) in a printable layout.
 *
 * Usage:
 *   <MaintenanceCertificateModal ticket={selectedTicket} hospitalList={hospitalList} onClose={() => setSelectedTicket(null)} />
 *
 * Props:
 *   ticket       -> a TicketResponse (null = closed)
 *   hospitalList -> hospitals, to show the hospital name
 *   onClose      -> called when the window is closed
 */
function MaintenanceCertificateModal({ ticket, hospitalList, onClose }) {
  if (!ticket) {
    return null;
  }

  // A ticket certified as NEEDS_REPAIR is closed, but the asset is held: show an amber banner.
  const isFitForUse = ticket.certifiedCondition !== ASSET_CONDITIONS.NEEDS_REPAIR;
  let statusText = 'VERIFIED MAINTENANCE CERTIFICATE — equipment serviced and cleared';
  if (!isFitForUse) {
    statusText = 'MAINTENANCE RECORDED — equipment held: needs further repair';
  }

  const fieldList = [
    { label: 'Asset ID', value: <span className="mono">{ticket.assetId}</span> },
    { label: 'Equipment', value: formatText(ticket.equipmentName) },
    { label: 'Serial Number', value: <span className="mono">{formatText(ticket.serialNumber)}</span> },
    { label: 'Hospital', value: getLocationName(hospitalList, ticket.hospitalId) },
    { label: 'Ticket ID', value: <span className="mono">{ticket.ticketId}</span> },
    { label: 'Reported Issue', value: formatText(ticket.issue) },
    { label: 'Certified Condition', value: <StatusBadge status={ticket.certifiedCondition} /> },
    { label: 'Raised Via', value: <StatusBadge status={ticket.source} /> },
    { label: 'Raised On', value: formatDate(ticket.createdAt) },
    { label: 'Completed On', value: formatDate(ticket.completedAt) },
  ];

  return (
    <Modal title={'Maintenance Certificate — ' + formatText(ticket.certificateNo)} isOpen onClose={onClose}>
      <CertificateView heading="Maintenance Certificate" certificateNo={ticket.certificateNo} isValid={isFitForUse}
        statusText={statusText} fieldList={fieldList} notes={ticket.description} notesLabel="Reported Problem"
        issuedBy={ticket.assignedTechnicianId} issuedAt={ticket.completedAt} />
    </Modal>
  );
}

export default MaintenanceCertificateModal;
