import { useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import KeyValue from '../../components/common/KeyValue';
import * as returnService from '../../services/returnService';
import { ASSET_CONDITIONS } from '../../constants/inventory';
import { RETURN_RECEIPT_CONDITION_OPTIONS } from '../../constants/rental';
import { formatText } from '../../utils/format';
import { textOrNull } from '../../utils/formValues';
import { NOTES_MAX_LENGTH } from '../../constants/validationRules';

/**
 * "Confirm Receipt" form for a returned rental unit (inside a Modal on Returns & Post-Return).
 * Ported from the "Confirm Receipt → Send to Maint & Cleaner" button of EquipCare_Updated/hospital-manager/returns.html,
 * now with the condition and notes the hospital records.
 * Calls POST /api/rental/returns/{id}/confirm-receipt with { condition, notes }. The server puts the unit in hospital
 * custody and creates a post-return maintenance ticket and sanitization request.
 *
 * Props:
 *   returnRow -> the return (ReturnResponse) with its rental attached as "rental"
 *   onSaved(updatedReturn), onCancel
 */
function ReturnReceiptForm({ returnRow, onSaved, onCancel }) {
  const [condition, setCondition] = useState(ASSET_CONDITIONS.GOOD);
  const [notes, setNotes] = useState('');
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  const rental = returnRow.rental || {};

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');
    try {
      setIsSaving(true);
      const updatedReturn = await returnService.confirmReceipt(returnRow.returnId, { condition, notes: textOrNull(notes) });
      onSaved(updatedReturn);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="kv-grid">
        <KeyValue label="Equipment">{formatText(rental.displayName)} <span className="mono small-text">({formatText(rental.assetId)})</span></KeyValue>
        <KeyValue label="Contract / Rental"><span className="mono">{formatText(rental.contractNo)} / {returnRow.rentalId}</span></KeyValue>
        <KeyValue label="Returned By">{formatText(rental.renterName)} · {formatText(rental.facilityName)}</KeyValue>
        <KeyValue label="Return Reason">{formatText(returnRow.reason)}</KeyValue>
      </div>

      <FormField label="Condition on Arrival" htmlFor="return-receipt-condition" required>
        <select id="return-receipt-condition" value={condition} onChange={(event) => setCondition(event.target.value)}>
          {RETURN_RECEIPT_CONDITION_OPTIONS.map((option) => (
            <option key={option.value} value={option.value}>{option.label}</option>
          ))}
        </select>
      </FormField>

      <FormField label="Receipt Notes" htmlFor="return-receipt-notes" hint="(optional)">
        <textarea id="return-receipt-notes" maxLength={NOTES_MAX_LENGTH} rows="3" value={notes} placeholder="e.g., Accessories complete, minor scratches on the casing"
          onChange={(event) => setNotes(event.target.value)} />
      </FormField>

      <div className="callout callout-teal">
        <span>
          Confirming puts the unit in your hospital&apos;s custody and sends it to the <strong>Maintenance</strong> and{' '}
          <strong>Sanitization</strong> teams. When both certify it, the unit becomes available in the rental catalog again.
        </span>
      </div>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Back</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>Confirm Receipt &rarr; Send to Maint &amp; Cleaner</button>
      </div>
    </form>
  );
}

export default ReturnReceiptForm;
