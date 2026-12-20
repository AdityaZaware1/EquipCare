import { useState } from 'react';
import ErrorMessage from './ErrorMessage';
import FormField from './FormField';
import { REASON_MAX_LENGTH } from '../../constants/validationRules';
import { getInputClass, validateRequired } from '../../utils/validators';

/**
 * A small form with ONE "reason" text box and a confirm button.
 * Used for "Cancel Request", "Cancel Allocation" (both send { reason } to the API)
 * and "Cancel Rental Request" (there the reason is optional).
 *
 * Usage:
 *   <ReasonForm introText="..." reasonLabel="Cancellation Reason" confirmLabel="Cancel Request"
 *     onConfirm={(reason) => requestService.cancelRequest(requestId, reason)}
 *     onSaved={handleCancelled} onCancel={closeModal} />
 *
 * Props:
 *   introText    -> text shown in a callout above the field
 *   reasonLabel  -> label of the text box
 *   placeholder  -> example text inside the box (optional)
 *   confirmLabel -> text of the red confirm button
 *   onConfirm    -> async function(reason) that calls the API and returns its result
 *   onSaved      -> called with the API result after success
 *   onCancel     -> called when the user clicks "Back"
 *   isReasonRequired -> optional, default true. false = the box may stay empty (onConfirm then gets '')
 */
function ReasonForm({ introText, reasonLabel, placeholder, confirmLabel, onConfirm, onSaved, onCancel, isReasonRequired = true }) {
  const [reason, setReason] = useState('');
  const [reasonError, setReasonError] = useState('');
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    if (isReasonRequired) {
      const requiredError = validateRequired(reason, reasonLabel);
      setReasonError(requiredError);
      if (requiredError) {
        return;
      }
    }

    try {
      setIsSaving(true);
      const result = await onConfirm(reason.trim());
      onSaved(result);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="callout callout-warn">
        <span>{introText}</span>
      </div>

      <FormField label={reasonLabel} htmlFor="reason-form-reason" required={isReasonRequired}
        hint={isReasonRequired ? '' : '(optional)'} error={reasonError}>
        <input id="reason-form-reason" type="text" value={reason} maxLength={REASON_MAX_LENGTH} placeholder={placeholder}
          onChange={(event) => setReason(event.target.value)} className={getInputClass(reasonError)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Back</button>
        <button type="submit" className="btn btn-danger" disabled={isSaving}>{confirmLabel}</button>
      </div>
    </form>
  );
}

export default ReasonForm;
