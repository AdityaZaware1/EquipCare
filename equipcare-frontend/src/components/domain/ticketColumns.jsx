// Table columns for a list of maintenance tickets (TicketResponse).
// Shared by the maintenance dashboard and queue, the inventory readiness page and the hospital dashboard.

import StatusBadge from '../common/StatusBadge';
import { getRoleLabel } from '../../constants/roles';
import { formatDate, formatText } from '../../utils/format';
import { getLocationCode } from '../../utils/lookups';

/**
 * hospitalList   -> hospitals, to show the hospital code
 * renderActions  -> function(ticket) that returns the buttons of the last column
 */
export function buildTicketColumns(hospitalList, renderActions) {
  return [
    { key: 'ticketId', label: 'Ticket ID', render: (ticket) => <strong className="mono">{ticket.ticketId}</strong> },
    {
      key: 'equipment',
      label: 'Equipment',
      render: (ticket) => (
        <>
          <strong>{formatText(ticket.equipmentName)}</strong> <span className="mono small-text muted-text">({ticket.assetId})</span>
        </>
      ),
    },
    { key: 'hospital', label: 'Hospital', render: (ticket) => <strong>{getLocationCode(hospitalList, ticket.hospitalId)}</strong> },
    {
      key: 'raisedBy',
      label: 'Raised By',
      render: (ticket) => (
        <>
          {formatText(ticket.raisedByUserId)}
          <div className="small-text muted-text">{getRoleLabel(ticket.raisedByRole)}</div>
        </>
      ),
    },
    { key: 'issue', label: 'Issue', render: (ticket) => formatText(ticket.issue) },
    {
      key: 'dates',
      label: 'Raised → Expected',
      render: (ticket) => <span className="small-text">{formatDate(ticket.createdAt) + ' → ' + formatDate(ticket.expectedDate)}</span>,
    },
    { key: 'status', label: 'Status', render: (ticket) => <StatusBadge status={ticket.status} /> },
    { key: 'actions', label: 'Action', render: renderActions },
  ];
}
