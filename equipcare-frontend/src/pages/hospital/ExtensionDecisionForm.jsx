import { useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import KeyValue from '../../components/common/KeyValue';
import * as extensionService from '../../services/extensionService';
import { formatCurrency, formatDate, formatText } from '../../utils/format';
import { textOrNull } from '../../utils/formValues';
import { getInputClass, validateRequired } from '../../utils/validators';
import { NOTES_MAX_LENGTH } from '../../constants/validationRules';

/**
 * Approve or Reject one pending rental extension (inside a Modal on Rental History).
 * New in Phase 6: the prototype extended the contract without asking the hospital (docs/01-frontend-analysis.md bug #18).
 * Calls POST /api/rental/extensions/{id}/decision with { approve, notes }. Notes are required when rejecting.
 *
 * Props:
 *   extension -> the ExtensionResponse (PENDING)
 *   rental    -> the RentalResponse it belongs to
 *   approve   -> true = Approve window, false = Reject window
 *   onSaved(updatedExtension), onCancel
 */
function ExtensionDecisionForm({ extension, rental, approve, onSaved, onCancel }) {
  const [notes, setNotes] = useState('');
  const [notesError, setNotesError] = useState('');
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    if (!approve) {
      const requiredError = validateRequired(notes, 'Rejection reason');
      setNotesError(requiredError);
      if (requiredError) {
        return;
      }
    }

    try {
      setIsSaving(true);
      const updatedExtension = await extensionService.decideExtension(extension.extensionId, { approve, notes: textOrNull(notes) });
      onSaved(updatedExtension);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setNotesError(saveError.fieldErrors.notes || '');
      setIsSaving(false);
    }
  }

  let introText = 'Approving moves the end date of contract ' + rental.contractNo + ' to ' + formatDate(extension.requestedEndDate) +
    ' and adds ' + formatCurrency(extension.addedCost) + ' to the total cost. The renter is notified.';
  let calloutClass = 'callout callout-teal';
  let confirmLabel = 'Approve Extension';
  let confirmClass = 'btn btn-primary';
  if (!approve) {
    introText = 'Rejecting keeps the current end date (' + formatDate(rental.endDate) + '). The renter is notified with your reason.';
    calloutClass = 'callout callout-warn';
    confirmLabel = 'Reject Extension';
    confirmClass = 'btn btn-danger';
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="kv-grid">
        <KeyValue label="Equipment">{rental.displayName} <span className="mono small-text">({rental.assetId})</span></KeyValue>
        <KeyValue label="Renter / Facility">{formatText(rental.renterName)} · {formatText(rental.facilityName)}</KeyValue>
        <KeyValue label="End Date (Old → New)">{formatDate(extension.previousEndDate)} → {formatDate(extension.requestedEndDate)}</KeyValue>
        <KeyValue label="Added">{extension.addedDays} Days · {formatCurrency(extension.addedCost)}</KeyValue>
        <KeyValue label="Renter's Reason">{formatText(extension.reason)}</KeyValue>
      </div>

      <div className={calloutClass}>
        <span>{introText}</span>
      </div>

      <FormField label={approve ? 'Approval Notes' : 'Rejection Reason'} htmlFor="extension-decision-notes" required={!approve}
        hint={approve ? '(optional)' : ''} error={notesError}>
        <textarea id="extension-decision-notes" maxLength={NOTES_MAX_LENGTH} rows="3" value={notes} onChange={(event) => setNotes(event.target.value)}
          placeholder={approve ? 'e.g., Approved, no internal demand this week' : 'e.g., Unit is booked for an internal procedure'}
          className={getInputClass(notesError)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Back</button>
        <button type="submit" className={confirmClass} disabled={isSaving}>{confirmLabel}</button>
      </div>
    </form>
  );
}

export default ExtensionDecisionForm;
