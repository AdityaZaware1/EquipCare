import { useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import StarRating from '../../components/common/StarRating';
import * as maintenanceService from '../../services/maintenanceService';
import { DEFAULT_FEEDBACK_RATING } from '../../constants/rental';
import { getInputClass, validateRequired } from '../../utils/validators';
import { NOTES_MAX_LENGTH } from '../../constants/validationRules';

const FEEDBACK_LABEL = 'Feedback Comments';

/**
 * "Service Feedback" form for a COMPLETED maintenance ticket (inside a Modal on Maintenance Tickets),
 * ported from the feedback window of EquipCare_Updated/external-renter/maintenance-history.html.
 * Calls POST /api/maintenance/tickets/{ticketId}/feedback with { rating (1-5), feedback }.
 *
 * Props: ticket (TicketResponse), onSaved(updatedTicket), onCancel
 */
function TicketFeedbackForm({ ticket, onSaved, onCancel }) {
  const [rating, setRating] = useState(ticket.rating || DEFAULT_FEEDBACK_RATING);
  const [feedback, setFeedback] = useState(ticket.feedback || '');
  const [feedbackError, setFeedbackError] = useState('');
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const requiredError = validateRequired(feedback, FEEDBACK_LABEL);
    setFeedbackError(requiredError);
    if (requiredError) {
      return;
    }

    try {
      setIsSaving(true);
      const updatedTicket = await maintenanceService.submitTicketFeedback(ticket.ticketId, { rating, feedback: feedback.trim() });
      onSaved(updatedTicket);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setFeedbackError(saveError.fieldErrors.feedback || '');
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <FormField label="Service Rating" htmlFor="ticket-feedback-rating" required>
        <StarRating rating={rating} onChange={setRating} />
      </FormField>

      <FormField label={FEEDBACK_LABEL} htmlFor="ticket-feedback-text" required error={feedbackError}>
        <textarea id="ticket-feedback-text" maxLength={NOTES_MAX_LENGTH} rows="3" value={feedback} placeholder="How was the repair service?"
          onChange={(event) => setFeedback(event.target.value)} className={getInputClass(feedbackError)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Cancel</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>Submit Feedback</button>
      </div>
    </form>
  );
}

export default TicketFeedbackForm;
