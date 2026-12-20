import StatusBadge from '../../components/common/StatusBadge';
import { formatCurrency } from '../../utils/format';
import { formatRentalPeriod } from '../../utils/rentals';

/**
 * Table columns for the renter's own rentals (My Rental History), ported from
 * EquipCare_Updated/external-renter/rental-history.html.
 *
 * renderActions -> function(rental) that returns the buttons of the last column.
 */
export function buildRenterRentalColumns(renderActions) {
  return [
    {
      key: 'contractNo',
      label: 'Contract ID',
      render: (rental) => (
        <span>
          <strong className="mono">{rental.contractNo}</strong>
          <div className="small-text muted-text mono">{rental.rentalId}</div>
        </span>
      ),
    },
    {
      key: 'displayName',
      label: 'Equipment',
      render: (rental) => (
        <span>
          <strong>{rental.displayName}</strong>
          <div className="small-text muted-text mono">{rental.assetId}</div>
        </span>
      ),
    },
    { key: 'hospitalName', label: 'Owning Hospital' },
    { key: 'period', label: 'Rental Period', render: (rental) => formatRentalPeriod(rental.startDate, rental.endDate) },
    { key: 'totalCost', label: 'Total Cost', render: (rental) => formatCurrency(rental.totalCost) },
    { key: 'status', label: 'Status', render: (rental) => <StatusBadge status={rental.status} /> },
    { key: 'actions', label: 'Actions', render: renderActions },
  ];
}
