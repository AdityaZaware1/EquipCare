import { useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import * as transferService from '../../services/transferService';
import { DELIVERY_CONDITION_OPTIONS, MIN_TRANSPORT_COST, RECEIVING_CONDITIONS } from '../../constants/sharing';
import { numberOrNull } from '../../utils/formValues';
import { getInputClass } from '../../utils/validators';

// Transport cost is optional; when filled in it must be a number of at least 0.
function validateTransportCost(costText) {
  if (costText.trim() === '') {
    return '';
  }
  const cost = Number(costText);
  if (Number.isNaN(cost) || cost < MIN_TRANSPORT_COST) {
    return 'Transport cost must be a number of at least ' + MIN_TRANSPORT_COST + '.';
  }
  return '';
}

/**
 * "Mark Delivered" form. Calls POST /api/inventory/transfers/{id}/deliver
 * with { deliveryCondition, transportCost }. The hospital manager is then asked to confirm receipt.
 *
 * Props: transfer, onSaved(updatedTransfer), onCancel
 */
function DeliverForm({ transfer, onSaved, onCancel }) {
  const [deliveryCondition, setDeliveryCondition] = useState(RECEIVING_CONDITIONS.GOOD);
  const [transportCost, setTransportCost] = useState('');
  const [costError, setCostError] = useState('');
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const costProblem = validateTransportCost(transportCost);
    setCostError(costProblem);
    if (costProblem) {
      return;
    }

    try {
      setIsSaving(true);
      const updatedTransfer = await transferService.deliverTransfer(transfer.transferId, {
        deliveryCondition,
        transportCost: numberOrNull(transportCost),
      });
      onSaved(updatedTransfer);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setCostError(saveError.fieldErrors.transportCost || '');
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="callout callout-teal">
        <span>
          Record the handover of <strong>{transfer.transferId}</strong> at the destination. Custody changes only after the
          hospital manager confirms receipt.
        </span>
      </div>

      <FormField label="Delivery Condition" htmlFor="deliver-condition" required>
        <select id="deliver-condition" value={deliveryCondition} onChange={(event) => setDeliveryCondition(event.target.value)}>
          {DELIVERY_CONDITION_OPTIONS.map((option) => (
            <option key={option.value} value={option.value}>{option.label}</option>
          ))}
        </select>
      </FormField>

      <FormField label="Transport Cost (₹)" htmlFor="deliver-cost" hint="(optional)" error={costError}>
        <input id="deliver-cost" type="number" min={MIN_TRANSPORT_COST} step="0.01" value={transportCost} placeholder="e.g., 160"
          className={getInputClass(costError)} onChange={(event) => setTransportCost(event.target.value)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Cancel</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>Mark Delivered</button>
      </div>
    </form>
  );
}

export default DeliverForm;
