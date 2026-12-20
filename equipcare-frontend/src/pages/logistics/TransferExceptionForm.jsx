import { useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import * as transferService from '../../services/transferService';
import { EXCEPTION_TYPE_OPTIONS, TRANSFER_EXCEPTION_TYPES } from '../../constants/sharing';
import { getInputClass, validateRequired } from '../../utils/validators';

/**
 * "Report Exception" form. Calls POST /api/inventory/transfers/{id}/exception with { exceptionType, reason }.
 * The server decides what happens to the assets (LOST -> investigation, others -> back to source or quarantine).
 *
 * Props: transfer, onSaved(updatedTransfer), onCancel
 */
function TransferExceptionForm({ transfer, onSaved, onCancel }) {
  const [exceptionType, setExceptionType] = useState(TRANSFER_EXCEPTION_TYPES.DELAYED);
  const [reason, setReason] = useState('');
  const [reasonError, setReasonError] = useState('');
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const requiredError = validateRequired(reason, 'Reason');
    setReasonError(requiredError);
    if (requiredError) {
      return;
    }

    try {
      setIsSaving(true);
      const updatedTransfer = await transferService.reportException(transfer.transferId, {
        exceptionType,
        reason: reason.trim(),
      });
      onSaved(updatedTransfer);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="callout callout-danger">
        <span>
          <strong>Exception on {transfer.transferId}:</strong> the transfer and its allocation are stopped and the
          Inventory Manager is notified.
        </span>
      </div>

      <FormField label="Exception Type" htmlFor="exception-type" required>
        <select id="exception-type" value={exceptionType} onChange={(event) => setExceptionType(event.target.value)}>
          {EXCEPTION_TYPE_OPTIONS.map((option) => (
            <option key={option.value} value={option.value}>{option.label}</option>
          ))}
        </select>
      </FormField>

      <FormField label="Reason" htmlFor="exception-reason" required error={reasonError}>
        <input id="exception-reason" type="text" value={reason} className={getInputClass(reasonError)}
          placeholder="e.g., Reported missing in transit — investigation started"
          onChange={(event) => setReason(event.target.value)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Cancel</button>
        <button type="submit" className="btn btn-danger" disabled={isSaving}>Report Exception</button>
      </div>
    </form>
  );
}

export default TransferExceptionForm;
