import { useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import RentalRequestSummary from './RentalRequestSummary';
import * as rentalRequestService from '../../services/rentalRequestService';
import { textOrNull } from '../../utils/formValues';
import { getInputClass, validateRequired } from '../../utils/validators';
import { NOTES_MAX_LENGTH } from '../../constants/validationRules';

/**
 * Approve or Reject one pending rental request (inside a Modal on Rental Requests).
 * Calls POST /api/rental/requests/{id}/decision with { approve, notes }. Notes are required when rejecting.
 * Approving creates the rental contract (Awaiting Dispatch) and notifies Logistics; rejecting releases the device.
 *
 * Props:
 *   request  -> the RentalRequestResponse to decide
 *   approve  -> true = Approve window, false = Reject window
 *   onSaved  -> called with the updated RentalRequestResponse
 *   onCancel -> called when the user clicks "Back"
 */
function RentalDecisionForm({ request, approve, onSaved, onCancel }) {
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
      const updatedRequest = await rentalRequestService.decideRentalRequest(request.requestId, {
        approve,
        notes: textOrNull(notes),
      });
      onSaved(updatedRequest);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setNotesError(saveError.fieldErrors.notes || '');
      setIsSaving(false);
    }
  }

  let introText = 'Approving creates rental contract ' + request.contractNo + ' (Awaiting Dispatch) and notifies the Logistics Team to schedule delivery. No Centralized Inventory approval is needed.';
  let calloutClass = 'callout callout-teal';
  let notesLabel = 'Approval Notes';
  let confirmLabel = 'Approve Request';
  let confirmClass = 'btn btn-primary';
  if (!approve) {
    introText = 'Rejecting releases the device back to the rental catalog and notifies the renter with your reason.';
    calloutClass = 'callout callout-warn';
    notesLabel = 'Rejection Reason';
    confirmLabel = 'Reject Request';
    confirmClass = 'btn btn-danger';
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <RentalRequestSummary request={request} />

      <div className={calloutClass}>
        <span>{introText}</span>
      </div>

      <FormField label={notesLabel} htmlFor="rental-decision-notes" required={!approve} hint={approve ? '(optional)' : ''}
        error={notesError}>
        <textarea id="rental-decision-notes" maxLength={NOTES_MAX_LENGTH} rows="3" value={notes} onChange={(event) => setNotes(event.target.value)}
          placeholder={approve ? 'e.g., Delivery on the start date, morning slot' : 'e.g., Device needed for an internal emergency'}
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

export default RentalDecisionForm;
