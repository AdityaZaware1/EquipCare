import { useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import * as supportTicketService from '../../services/supportTicketService';
import { SUPPORT_RESOLUTION_MAX_LENGTH } from '../../constants/support';
import { getInputClass, validateRequired } from '../../utils/validators';

const NOTES_LABEL = 'Resolution Notes';

/**
 * "Resolve support ticket" form (inside a Modal). The notes are required: they are shown to the renter
 * (the server notifies the renter when the ticket has one). Calls POST /support-tickets/{id}/resolve.
 *
 * Props:
 *   ticket -> the SupportTicketResponse to resolve
 *   onSaved(updatedTicket), onCancel
 */
function ResolveSupportTicketForm({ ticket, onSaved, onCancel }) {
  const [resolutionNotes, setResolutionNotes] = useState('');
  const [notesError, setNotesError] = useState('');
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const requiredError = validateRequired(resolutionNotes, NOTES_LABEL);
    setNotesError(requiredError);
    if (requiredError) {
      return;
    }

    try {
      setIsSaving(true);
      const updatedTicket = await supportTicketService.resolveSupportTicket(ticket.ticketId, resolutionNotes.trim());
      onSaved(updatedTicket);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="callout callout-teal">
        <span>
          <strong>{ticket.subject}</strong> — {ticket.categoryLabel}, {ticket.priorityLabel} priority.
          {ticket.renterId && ' The renter will be notified with your notes.'}
        </span>
      </div>

      <FormField label={NOTES_LABEL} htmlFor="resolve-notes" required hint={'(max ' + SUPPORT_RESOLUTION_MAX_LENGTH + ' characters)'}
        error={notesError}>
        <textarea id="resolve-notes" rows="4" value={resolutionNotes} maxLength={SUPPORT_RESOLUTION_MAX_LENGTH}
          placeholder="What was done to fix the problem..."
          className={getInputClass(notesError)} onChange={(event) => setResolutionNotes(event.target.value)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Back</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>Mark Resolved</button>
      </div>
    </form>
  );
}

export default ResolveSupportTicketForm;
