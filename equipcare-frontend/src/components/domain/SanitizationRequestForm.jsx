import { useState } from 'react';
import ErrorMessage from '../common/ErrorMessage';
import FormField from '../common/FormField';
import AssetSummaryCallout from './AssetSummaryCallout';
import * as sanitizationService from '../../services/sanitizationService';
import { SANITIZATION_REASON_OPTIONS } from '../../constants/maintenance';
import { getTodayIsoDate } from '../../utils/format';
import { getInputClass, hasNoErrors, validateDateNotInPast, validateRequired } from '../../utils/validators';
import { NOTES_MAX_LENGTH } from '../../constants/validationRules';

const DATE_LABEL = 'Preferred Sanitization Date';
const NOTES_LABEL = 'Additional Notes';

function validateRequestForm(preferredDate, notes) {
  return {
    preferredDate: validateDateNotInPast(preferredDate, DATE_LABEL),
    notes: validateRequired(notes, NOTES_LABEL),
  };
}

/**
 * "Request Sanitization" form (inside a Modal), ported from the prototype's raise-sanitization page
 * (EquipCare_Updated/external-renter/raise-sanitization.html).
 * Used by the hospital manager (My Hospital Inventory) and by the external renter (an active rental).
 * Calls POST /api/maintenance/sanitization/requests with { assetId, preferredDate, reason, notes, rentalId }.
 * It only creates a request for the Sanitization Team; the asset's status does not change.
 *
 * Props:
 *   asset         -> { assetId, equipmentName, serialNumber } (an AssetResponse, or built from a rental)
 *   locationName  -> hospital name shown in the blue box (optional)
 *   rentalId      -> optional; set when a renter sends the request for one of their rentals
 *   reasonOptions -> optional list of reasons for the dropdown (default: the hospital list)
 *   onSaved(createdRequest), onCancel
 */
function SanitizationRequestForm({ asset, locationName, rentalId = null, reasonOptions = SANITIZATION_REASON_OPTIONS, onSaved, onCancel }) {
  const [preferredDate, setPreferredDate] = useState(getTodayIsoDate());
  const [reason, setReason] = useState(reasonOptions[0]);
  const [notes, setNotes] = useState('');
  const [formErrors, setFormErrors] = useState({});
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const errors = validateRequestForm(preferredDate, notes);
    setFormErrors(errors);
    if (!hasNoErrors(errors)) {
      return;
    }

    try {
      setIsSaving(true);
      const createdRequest = await sanitizationService.createSanitizationRequest({
        assetId: asset.assetId,
        preferredDate,
        reason,
        notes: notes.trim(),
        rentalId,
      });
      onSaved(createdRequest);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setFormErrors(saveError.fieldErrors);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <AssetSummaryCallout assetId={asset.assetId} equipmentName={asset.equipmentName} serialNumber={asset.serialNumber}
        locationName={locationName} extraText={rentalId ? 'Rental: ' + rentalId : ''} />

      <div className="grid-form-2">
        <FormField label="Sanitization Reason" htmlFor="sanitization-request-reason" required>
          <select id="sanitization-request-reason" value={reason} onChange={(event) => setReason(event.target.value)}>
            {reasonOptions.map((option) => (
              <option key={option} value={option}>{option}</option>
            ))}
          </select>
        </FormField>

        <FormField label={DATE_LABEL} htmlFor="sanitization-request-date" required error={formErrors.preferredDate}>
          <input id="sanitization-request-date" type="date" value={preferredDate} min={getTodayIsoDate()}
            className={getInputClass(formErrors.preferredDate)} onChange={(event) => setPreferredDate(event.target.value)} />
        </FormField>
      </div>

      <FormField label={NOTES_LABEL} htmlFor="sanitization-request-notes" required error={formErrors.notes}>
        <textarea id="sanitization-request-notes" maxLength={NOTES_MAX_LENGTH} rows="3" value={notes}
          placeholder="Specify ward location, contamination risk, or urgency..."
          className={getInputClass(formErrors.notes)} onChange={(event) => setNotes(event.target.value)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Cancel</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>Submit Sanitization Request</button>
      </div>
    </form>
  );
}

export default SanitizationRequestForm;
