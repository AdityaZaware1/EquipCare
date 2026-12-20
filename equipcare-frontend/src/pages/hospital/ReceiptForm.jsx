import { useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import * as transferService from '../../services/transferService';
import { RECEIVING_CONDITIONS, RECEIVING_CONDITION_OPTIONS } from '../../constants/sharing';
import { formatTransferAssetIds } from '../../utils/transfers';
import { textOrNull } from '../../utils/formValues';
import { getInputClass, validateRequired } from '../../utils/validators';

/**
 * "Confirm Receipt" / "Reject Delivery" form (inside a Modal on Incoming Transfers and the Hospital Dashboard).
 * Calls POST /api/inventory/transfers/{transferId}/receipt with { accept, receivingCondition, notes }.
 * Accepting moves custody to this hospital; rejecting quarantines the assets (the server does this).
 *
 * Props:
 *   transfer -> the TransferResponse being received
 *   accept   -> true = Confirm Receipt, false = Reject
 *   onSaved  -> called with (updatedTransfer, accept)
 *   onCancel -> called when the user clicks Cancel
 */
function ReceiptForm({ transfer, accept, onSaved, onCancel }) {
  const [receivingCondition, setReceivingCondition] = useState(accept ? RECEIVING_CONDITIONS.GOOD : RECEIVING_CONDITIONS.DAMAGED);
  const [notes, setNotes] = useState('');
  const [notesError, setNotesError] = useState('');
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    // When rejecting, the inventory and maintenance teams need to know why.
    let requiredError = '';
    if (!accept) {
      requiredError = validateRequired(notes, 'Rejection notes');
    }
    setNotesError(requiredError);
    if (requiredError) {
      return;
    }

    try {
      setIsSaving(true);
      const updatedTransfer = await transferService.confirmReceipt(transfer.transferId, {
        accept,
        receivingCondition,
        notes: textOrNull(notes),
      });
      onSaved(updatedTransfer, accept);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      {accept && (
        <div className="callout callout-teal">
          <span>
            <strong>Formal Receipt:</strong> confirming moves custody of {formatTransferAssetIds(transfer)} to your branch.
            Ownership stays with the central organization.
          </span>
        </div>
      )}
      {!accept && (
        <div className="callout callout-danger">
          <span>
            <strong>Reject Delivery:</strong> the units {formatTransferAssetIds(transfer)} will be quarantined and sent to
            the maintenance team for inspection.
          </span>
        </div>
      )}

      <FormField label="Receiving Condition" htmlFor="receipt-condition" required>
        <select id="receipt-condition" value={receivingCondition} onChange={(event) => setReceivingCondition(event.target.value)}>
          {RECEIVING_CONDITION_OPTIONS.map((option) => (
            <option key={option.value} value={option.value}>{option.label}</option>
          ))}
        </select>
      </FormField>

      <FormField label={accept ? 'Receipt Notes' : 'Rejection Notes'} htmlFor="receipt-notes" required={!accept}
        hint={accept ? '(optional)' : ''} error={notesError}>
        <input id="receipt-notes" type="text" value={notes} className={getInputClass(notesError)}
          placeholder={accept ? 'e.g., Received at ICU store, seals intact' : 'e.g., Cracked display panel on arrival'}
          onChange={(event) => setNotes(event.target.value)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Cancel</button>
        <button type="submit" className={accept ? 'btn btn-primary' : 'btn btn-danger'} disabled={isSaving}>
          {accept ? 'Confirm Receipt' : 'Reject Delivery'}
        </button>
      </div>
    </form>
  );
}

export default ReceiptForm;
