import { useEffect, useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import InfoField from '../../components/common/InfoField';
import * as extensionService from '../../services/extensionService';
import * as rentalRequestService from '../../services/rentalRequestService';
import { DEFAULT_EXTENSION_DAYS, MAX_RENTAL_DAYS, MIN_EXTENSION_DAYS } from '../../constants/rental';
import { addDaysToDate, formatCurrency, formatDate } from '../../utils/format';
import { getInputClass, hasNoErrors, validateRequired, validateWholeNumber } from '../../utils/validators';
import { countRentalDays, estimateRentalCost } from '../../utils/rentals';
import { NOTES_MAX_LENGTH } from '../../constants/validationRules';

const DAYS_LABEL = 'Extension Duration (Days)';
const REASON_LABEL = 'Reason for Extension';

function validateExtensionForm(extensionDays, reason) {
  return {
    extensionDays: validateWholeNumber(extensionDays, DAYS_LABEL, MIN_EXTENSION_DAYS),
    reason: validateRequired(reason, REASON_LABEL),
  };
}

// The new end date for the typed number of days ('' while the number is not valid yet).
function calculateNewEndDate(currentEndDate, extensionDays) {
  const days = Number(extensionDays);
  if (!Number.isInteger(days) || days < MIN_EXTENSION_DAYS) {
    return '';
  }
  return addDaysToDate(currentEndDate, days);
}

/**
 * "Rental Extension Form" (inside a Modal), ported from EquipCare_Updated/external-renter/rental-extension.html.
 * Change from the prototype: this is a REQUEST that the owning hospital approves or rejects (it does not change
 * the contract by itself). Calls POST /api/rental/rentals/{id}/extensions with { newEndDate, reason }.
 * The extra cost shown is a preview (days × the daily rate of the original request); the server calculates it.
 *
 * Props: rental (RentalResponse), onSaved(createdExtension), onCancel
 */
function ExtendRentalForm({ rental, onSaved, onCancel }) {
  const [dailyRate, setDailyRate] = useState(null);
  const [extensionDays, setExtensionDays] = useState(String(DEFAULT_EXTENSION_DAYS));
  const [reason, setReason] = useState('');
  const [formErrors, setFormErrors] = useState({});
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  // The daily rate snapshot lives on the original request. Only needed for the preview, so a failure is not fatal.
  useEffect(() => {
    async function loadDailyRate() {
      try {
        const request = await rentalRequestService.getRentalRequestById(rental.requestId);
        setDailyRate(request.dailyRate);
      } catch (error) {
        console.warn('Could not load the daily rate of request ' + rental.requestId + ':', error.message);
      }
    }
    loadDailyRate();
  }, [rental.requestId]);

  const newEndDate = calculateNewEndDate(rental.endDate, extensionDays);
  const totalDays = countRentalDays(rental.startDate, newEndDate);

  let estimatedCost = null;
  if (newEndDate && dailyRate !== null) {
    estimatedCost = estimateRentalCost(Number(extensionDays), dailyRate);
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const errors = validateExtensionForm(extensionDays, reason);
    setFormErrors(errors);
    if (!hasNoErrors(errors)) {
      return;
    }

    try {
      setIsSaving(true);
      const createdExtension = await extensionService.requestExtension(rental.rentalId, { newEndDate, reason: reason.trim() });
      onSaved(createdExtension);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setFormErrors(saveError.fieldErrors);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="grid-3">
        <InfoField label="Rental Contract ID"><span className="mono">{rental.contractNo}</span></InfoField>
        <InfoField label="Equipment">{rental.displayName} <span className="mono small-text">({rental.assetId})</span></InfoField>
        <InfoField label="Owning Hospital (Approver)">{rental.hospitalName}</InfoField>
        <InfoField label="Current Start Date">{formatDate(rental.startDate)}</InfoField>
        <InfoField label="Current End Date">{formatDate(rental.endDate)}</InfoField>
        <InfoField label="Daily Rate">{formatCurrency(dailyRate)}</InfoField>
      </div>

      <div className="grid-form-3">
        <FormField label={DAYS_LABEL} htmlFor="extend-days" required error={formErrors.extensionDays}>
          <input id="extend-days" type="number" min={MIN_EXTENSION_DAYS} value={extensionDays}
            onChange={(event) => setExtensionDays(event.target.value)} className={getInputClass(formErrors.extensionDays)} />
        </FormField>
        <FormField label="New End Date" htmlFor="extend-end" error={formErrors.newEndDate}>
          <input id="extend-end" type="text" value={formatDate(newEndDate)} readOnly />
        </FormField>
        <FormField label="Estimated Additional Cost" htmlFor="extend-cost">
          <input id="extend-cost" type="text" value={formatCurrency(estimatedCost)} readOnly />
        </FormField>
      </div>

      {totalDays > MAX_RENTAL_DAYS && (
        <div className="callout callout-warn">
          <span>The whole rental would be {totalDays} days; a rental can be at most {MAX_RENTAL_DAYS} days.</span>
        </div>
      )}

      <FormField label={REASON_LABEL} htmlFor="extend-reason" required error={formErrors.reason}>
        <textarea id="extend-reason" maxLength={NOTES_MAX_LENGTH} rows="3" value={reason} placeholder="Please provide detailed justification for extension request..."
          onChange={(event) => setReason(event.target.value)} className={getInputClass(formErrors.reason)} />
      </FormField>

      <div className="callout callout-info">
        <span>
          The extension is sent to <strong>{rental.hospitalName}</strong> for approval. Your end date and cost change only
          after the hospital approves it. The final cost is calculated by the server.
        </span>
      </div>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Back</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>Submit Extension Request</button>
      </div>
    </form>
  );
}

export default ExtendRentalForm;
