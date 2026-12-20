import { useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import * as returnService from '../../services/returnService';
import { RECALL_REASON_OPTIONS, RECALL_URGENCY_OPTIONS } from '../../constants/rental';
import { formatText } from '../../utils/format';
import { getInputClass, validateRequired } from '../../utils/validators';
import { NOTES_MAX_LENGTH } from '../../constants/validationRules';

const NOTES_LABEL = 'Recall Justification & Pickup Notes';

/**
 * "Recall Equipment" form (inside a Modal on Rental History), ported from the recall window of
 * EquipCare_Updated/hospital-manager/rental-history.html.
 * Calls POST /api/rental/rentals/{id}/recall with { reason, urgency, notes }. The server ends the contract,
 * creates a return and schedules a logistics return pickup (URGENT for Critical / High).
 *
 * Props: rental (RentalResponse, ACTIVE), onSaved(createdRecall), onCancel
 */
function RecallForm({ rental, onSaved, onCancel }) {
  const [reason, setReason] = useState(RECALL_REASON_OPTIONS[0]);
  const [urgency, setUrgency] = useState(RECALL_URGENCY_OPTIONS[0].value);
  const [notes, setNotes] = useState('');
  const [notesError, setNotesError] = useState('');
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const requiredError = validateRequired(notes, NOTES_LABEL);
    setNotesError(requiredError);
    if (requiredError) {
      return;
    }

    try {
      setIsSaving(true);
      const createdRecall = await returnService.recallRental(rental.rentalId, { reason, urgency, notes: notes.trim() });
      onSaved(createdRecall);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setNotesError(saveError.fieldErrors.notes || '');
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="callout callout-danger">
        <span>
          <strong>Emergency Recall &amp; Return Dispatch:</strong> Confirming this recall terminates rental contract{' '}
          <strong>{rental.contractNo}</strong> with {formatText(rental.facilityName)} and immediately schedules a{' '}
          <strong>Logistics Return Pickup</strong> back to your hospital.
        </span>
      </div>

      <FormField label="Recall Reason" htmlFor="recall-reason" required>
        <select id="recall-reason" value={reason} onChange={(event) => setReason(event.target.value)}>
          {RECALL_REASON_OPTIONS.map((option) => (
            <option key={option} value={option}>{option}</option>
          ))}
        </select>
      </FormField>

      <FormField label="Urgency Level" htmlFor="recall-urgency" required>
        <select id="recall-urgency" value={urgency} onChange={(event) => setUrgency(event.target.value)}>
          {RECALL_URGENCY_OPTIONS.map((option) => (
            <option key={option.value} value={option.value}>{option.label}</option>
          ))}
        </select>
      </FormField>

      <FormField label={NOTES_LABEL} htmlFor="recall-notes" required error={notesError}>
        <textarea id="recall-notes" maxLength={NOTES_MAX_LENGTH} rows="3" value={notes} placeholder="Explain reason for recalling this equipment..."
          onChange={(event) => setNotes(event.target.value)} className={getInputClass(notesError)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Cancel</button>
        <button type="submit" className="btn btn-danger" disabled={isSaving}>Confirm Recall &amp; Dispatch Logistics Pickup</button>
      </div>
    </form>
  );
}

export default RecallForm;
