import { useState } from 'react';
import ErrorMessage from '../common/ErrorMessage';
import FormField from '../common/FormField';
import * as supportTicketService from '../../services/supportTicketService';
import {
  DEFAULT_SUPPORT_PRIORITY,
  SUPPORT_CATEGORY_OPTIONS,
  SUPPORT_DESCRIPTION_MAX_LENGTH,
  SUPPORT_SUBJECT_MAX_LENGTH,
} from '../../constants/support';
import { textOrNull } from '../../utils/formValues';
import { getInputClass, hasNoErrors, validateRequired } from '../../utils/validators';

const SUBJECT_LABEL = 'Subject';
const DESCRIPTION_LABEL = 'Description';
const NO_DELIVERY_VALUE = '';

function validateSupportForm(subject, description) {
  return {
    subject: validateRequired(subject, SUBJECT_LABEL),
    description: validateRequired(description, DESCRIPTION_LABEL),
  };
}

/**
 * "New support ticket" form (inside a Modal), used by two pages:
 *   - Logistics Support Tickets ("New Ticket"): pick any delivery, every priority.
 *   - Renter Rental Details ("Report a delivery problem"): the rental is fixed, the delivery is one of its legs,
 *     and URGENT is not offered (the server refuses it for renters).
 * Calls POST /api/logistics/support-tickets with { deliveryId, rentalId, category, priority, subject, description };
 * the server fills in the job, equipment, hospital, renter, raiser and source.
 *
 * Props:
 *   introText       -> text in the blue box at the top
 *   deliveryOptions -> list of { value: deliveryId, label } for the delivery dropdown
 *   noDeliveryLabel -> text of the "no specific delivery" choice
 *   defaultDeliveryId -> optional; the delivery chosen at the start
 *   rentalId        -> optional; sent with the ticket (renter page)
 *   priorityOptions -> list of { value, label }
 *   defaultCategory -> the category chosen at the start
 *   submitLabel     -> text of the submit button
 *   onSaved(createdTicket), onCancel
 */
function SupportTicketForm({
  introText,
  deliveryOptions,
  noDeliveryLabel,
  defaultDeliveryId = NO_DELIVERY_VALUE,
  rentalId = null,
  priorityOptions,
  defaultCategory,
  submitLabel,
  onSaved,
  onCancel,
}) {
  const [deliveryId, setDeliveryId] = useState(defaultDeliveryId);
  const [category, setCategory] = useState(defaultCategory);
  const [priority, setPriority] = useState(DEFAULT_SUPPORT_PRIORITY);
  const [subject, setSubject] = useState('');
  const [description, setDescription] = useState('');
  const [formErrors, setFormErrors] = useState({});
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const errors = validateSupportForm(subject, description);
    setFormErrors(errors);
    if (!hasNoErrors(errors)) {
      return;
    }

    try {
      setIsSaving(true);
      const createdTicket = await supportTicketService.createSupportTicket({
        deliveryId: textOrNull(deliveryId),
        rentalId,
        category,
        priority,
        subject: subject.trim(),
        description: description.trim(),
      });
      onSaved(createdTicket);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setFormErrors(saveError.fieldErrors);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="callout callout-info">
        <span>{introText}</span>
      </div>

      <FormField label="Delivery" htmlFor="support-delivery" error={formErrors.deliveryId}>
        <select id="support-delivery" value={deliveryId} onChange={(event) => setDeliveryId(event.target.value)}>
          <option value={NO_DELIVERY_VALUE}>{noDeliveryLabel}</option>
          {deliveryOptions.map((option) => (
            <option key={option.value} value={option.value}>{option.label}</option>
          ))}
        </select>
      </FormField>

      <div className="grid-form-2">
        <FormField label="Category" htmlFor="support-category" required error={formErrors.category}>
          <select id="support-category" value={category} onChange={(event) => setCategory(event.target.value)}>
            {SUPPORT_CATEGORY_OPTIONS.map((option) => (
              <option key={option.value} value={option.value}>{option.label}</option>
            ))}
          </select>
        </FormField>

        <FormField label="Priority" htmlFor="support-priority" required error={formErrors.priority}>
          <select id="support-priority" value={priority} onChange={(event) => setPriority(event.target.value)}>
            {priorityOptions.map((option) => (
              <option key={option.value} value={option.value}>{option.label}</option>
            ))}
          </select>
        </FormField>
      </div>

      <FormField label={SUBJECT_LABEL} htmlFor="support-subject" required hint={'(max ' + SUPPORT_SUBJECT_MAX_LENGTH + ' characters)'}
        error={formErrors.subject}>
        <input id="support-subject" type="text" value={subject} maxLength={SUPPORT_SUBJECT_MAX_LENGTH}
          placeholder="e.g., Driver could not verify the OTP at the gate"
          className={getInputClass(formErrors.subject)} onChange={(event) => setSubject(event.target.value)} />
      </FormField>

      <FormField label={DESCRIPTION_LABEL} htmlFor="support-description" required
        hint={'(max ' + SUPPORT_DESCRIPTION_MAX_LENGTH + ' characters)'} error={formErrors.description}>
        <textarea id="support-description" rows="4" value={description} maxLength={SUPPORT_DESCRIPTION_MAX_LENGTH}
          placeholder="What happened, when, and what is needed now..."
          className={getInputClass(formErrors.description)} onChange={(event) => setDescription(event.target.value)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Cancel</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>{submitLabel}</button>
      </div>
    </form>
  );
}

export default SupportTicketForm;
