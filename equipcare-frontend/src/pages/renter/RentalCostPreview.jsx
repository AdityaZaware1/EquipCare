import InfoField from '../../components/common/InfoField';
import { MAX_RENTAL_DAYS } from '../../constants/rental';
import { formatCurrency } from '../../utils/format';
import { countRentalDays, estimateRentalCost } from '../../utils/rentals';

// Warning under the numbers when the period is outside the limits (the server checks again and decides).
function getPeriodWarning(numberOfDays, minRentalDays) {
  if (numberOfDays === 0) {
    return 'Choose a start and an end date (the end date cannot be before the start date).';
  }
  if (numberOfDays < minRentalDays) {
    return 'This equipment has a minimum rental period of ' + minRentalDays + ' days.';
  }
  if (numberOfDays > MAX_RENTAL_DAYS) {
    return 'A single rental request can be at most ' + MAX_RENTAL_DAYS + ' days.';
  }
  return '';
}

/**
 * The cost calculator on the Equipment Details page (prototype: the "Estimated Rental Cost" box).
 * PREVIEW ONLY: days × daily rate, counting both the start and the end date. The deposit is shown
 * separately. The real cost is calculated by rental-service when the request is submitted.
 *
 * Props:
 *   startDate, endDate -> "YYYY-MM-DD" from the request form
 *   catalogItem        -> a CatalogItemResponse (dailyRate, securityDeposit, minRentalDays)
 */
function RentalCostPreview({ startDate, endDate, catalogItem }) {
  const numberOfDays = countRentalDays(startDate, endDate);
  const rentalCost = estimateRentalCost(numberOfDays, catalogItem.dailyRate);
  const periodWarning = getPeriodWarning(numberOfDays, catalogItem.minRentalDays);

  return (
    <div className="rental-cost-preview">
      <div className="rental-cost-preview-title">Estimated Rental Cost</div>
      <div className="rental-cost-preview-grid">
        <InfoField label="Rental Days">{numberOfDays} Days</InfoField>
        <InfoField label={'Rental Cost (' + formatCurrency(catalogItem.dailyRate) + ' × ' + numberOfDays + ')'}>
          {formatCurrency(rentalCost)}
        </InfoField>
        <InfoField label="Security Deposit (refundable)">{formatCurrency(catalogItem.securityDeposit)}</InfoField>
      </div>
      {periodWarning && <div className="rental-cost-preview-warning">{periodWarning}</div>}
      <div className="small-text muted-text">
        Minimum rental period: {catalogItem.minRentalDays} days. Start and end dates both count as rental days.
        This is an estimate; the final cost is confirmed by the server when you submit.
      </div>
    </div>
  );
}

export default RentalCostPreview;
