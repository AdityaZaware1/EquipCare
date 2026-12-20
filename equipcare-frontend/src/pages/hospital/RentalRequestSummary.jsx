import KeyValue from '../../components/common/KeyValue';
import StatusBadge from '../../components/common/StatusBadge';
import { formatCurrency, formatDateTime, formatText } from '../../utils/format';
import { formatRentalPeriod } from '../../utils/rentals';

/**
 * Label/value boxes with the main facts of one rental request (hospital manager side).
 * Used in the "View Details" window and at the top of the Approve / Reject window.
 *
 * Props:
 *   request -> a RentalRequestResponse
 */
function RentalRequestSummary({ request }) {
  return (
    <div className="kv-grid">
      <KeyValue label="Equipment">
        {request.displayName} <span className="mono small-text">({request.catalogItemId} / {request.assetId})</span>
      </KeyValue>
      <KeyValue label="Status"><StatusBadge status={request.status} /></KeyValue>
      <KeyValue label="Requested By">{formatText(request.renterName)} <span className="mono small-text">({request.renterId})</span></KeyValue>
      <KeyValue label="Facility">{formatText(request.facilityName)}</KeyValue>
      <KeyValue label="Rental Period">{formatRentalPeriod(request.startDate, request.endDate)} ({request.durationDays} Days)</KeyValue>
      <KeyValue label="Contract No.">{formatText(request.contractNo)}</KeyValue>
      <KeyValue label="Rental Cost">{formatCurrency(request.rentalCost)} ({formatCurrency(request.dailyRate)} / Day)</KeyValue>
      <KeyValue label="Security Deposit">{formatCurrency(request.securityDeposit)}</KeyValue>
      <KeyValue label="Delivery Address">{formatText(request.deliveryAddress)}</KeyValue>
      <KeyValue label="Requested On">{formatDateTime(request.createdAt)}</KeyValue>
      <KeyValue label="Purpose / Notes">{formatText(request.notes)}</KeyValue>
      {request.decidedAt && (
        <KeyValue label={'Decision Notes (' + formatText(request.decidedBy) + ', ' + formatDateTime(request.decidedAt) + ')'}>
          {formatText(request.decisionNotes)}
        </KeyValue>
      )}
      {request.rentalId && <KeyValue label="Rental"><span className="mono">{request.rentalId}</span></KeyValue>}
    </div>
  );
}

export default RentalRequestSummary;
