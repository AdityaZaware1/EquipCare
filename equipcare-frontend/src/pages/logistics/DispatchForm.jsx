import { useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import * as transferService from '../../services/transferService';
import { textOrNull } from '../../utils/formValues';
import { formatTransferAssetIds } from '../../utils/transfers';

/**
 * "Dispatch" confirmation. Calls POST /api/inventory/transfers/{id}/dispatch with { vehicleDetails } (optional).
 * The server re-checks that every asset is still safe to move and answers 400 naming the failing asset.
 *
 * Props: transfer, onSaved(updatedTransfer), onCancel
 */
function DispatchForm({ transfer, onSaved, onCancel }) {
  const [vehicleDetails, setVehicleDetails] = useState(transfer.vehicleDetails || '');
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    try {
      setIsSaving(true);
      const updatedTransfer = await transferService.dispatchTransfer(transfer.transferId, {
        vehicleDetails: textOrNull(vehicleDetails),
      });
      onSaved(updatedTransfer);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="callout callout-info">
        <span>
          <strong>Dispatch:</strong> {formatTransferAssetIds(transfer)} go <span className="mono">IN_TRANSIT</span> under
          logistics custody. Destination stock changes only after the hospital confirms receipt.
        </span>
      </div>

      <FormField label="Vehicle Details" htmlFor="dispatch-vehicle" hint="(optional)">
        <input id="dispatch-vehicle" type="text" value={vehicleDetails} placeholder="e.g., Medical Van MH-12-AB-4521"
          onChange={(event) => setVehicleDetails(event.target.value)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Cancel</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>Confirm Dispatch</button>
      </div>
    </form>
  );
}

export default DispatchForm;
