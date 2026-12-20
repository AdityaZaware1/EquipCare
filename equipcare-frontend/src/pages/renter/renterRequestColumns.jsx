import StatusBadge from '../../components/common/StatusBadge';
import { formatCurrency, formatDate } from '../../utils/format';
import { formatRentalPeriod } from '../../utils/rentals';

/**
 * Table columns for the renter's own rental requests (Renter Dashboard and My Requests).
 * Ported from the tables of EquipCare_Updated/external-renter/dashboard.html and my-requests.html.
 *
 * renderActions -> function(request) that returns the buttons of the last column.
 */
export function buildRenterRequestColumns(renderActions) {
  return [
    {
      key: 'requestId',
      label: 'Request ID',
      render: (request) => <strong className="mono">{request.requestId}</strong>,
    },
    {
      key: 'displayName',
      label: 'Equipment',
      render: (request) => (
        <span>
          <strong>{request.displayName}</strong>
          <div className="small-text muted-text mono">{request.catalogItemId}</div>
        </span>
      ),
    },
    { key: 'hospitalName', label: 'Owning Hospital' },
    { key: 'createdAt', label: 'Request Date', render: (request) => formatDate(request.createdAt) },
    {
      key: 'period',
      label: 'Rental Period',
      render: (request) => (
        <span>
          {formatRentalPeriod(request.startDate, request.endDate)}
          <div className="small-text muted-text">{request.durationDays} Days</div>
        </span>
      ),
    },
    { key: 'rentalCost', label: 'Cost', render: (request) => formatCurrency(request.rentalCost) },
    { key: 'status', label: 'Status', render: (request) => <StatusBadge status={request.status} /> },
    { key: 'actions', label: 'Actions', render: renderActions },
  ];
}
