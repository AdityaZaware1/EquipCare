import { useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import * as assetService from '../../services/assetService';
import { USAGE_ACTIONS } from '../../constants/inventory';
import { getStatusLabel } from '../../constants/statuses';
import { validateRequired, getInputClass } from '../../utils/validators';

/**
 * "Mark Equipment In Use" form (inside a Modal on My Hospital Inventory).
 * Calls POST /api/inventory/assets/{assetId}/usage with action START_USE.
 * The server checks that the asset is available and cleared, and we show its message if not.
 *
 * Props:
 *   asset    -> the AssetResponse
 *   onSaved  -> called with the updated asset
 *   onCancel -> called when the user clicks Cancel
 */
function MarkInUseForm({ asset, onSaved, onCancel }) {
  const [wardLocation, setWardLocation] = useState(asset.locationLabel || '');
  const [notes, setNotes] = useState('');
  const [wardError, setWardError] = useState('');
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  function handleWardChange(event) {
    setWardLocation(event.target.value);
    setWardError('');
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const error = validateRequired(wardLocation, 'Ward / clinical department');
    setWardError(error);
    if (error) {
      return;
    }

    try {
      setIsSaving(true);
      const updatedAsset = await assetService.setAssetUsage(asset.assetId, {
        action: USAGE_ACTIONS.START_USE,
        wardLocation: wardLocation.trim(),
        notes: notes.trim(),
      });
      onSaved(updatedAsset);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setWardError(saveError.fieldErrors.wardLocation || '');
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="callout callout-info">
        <span>
          Marking <strong>{asset.equipmentName}</strong> ({getStatusLabel(asset.poolType)}) as <strong>In Use</strong> locks it
          for your hospital's clinical care and prevents Centralized Inventory from transferring it to another branch until released.
        </span>
      </div>

      <FormField label="Ward / Clinical Department" htmlFor="mark-in-use-ward" required error={wardError}>
        <input id="mark-in-use-ward" type="text" value={wardLocation} placeholder="e.g., ICU Bed 3, OT Room 2"
          onChange={handleWardChange} className={getInputClass(wardError)} />
      </FormField>

      <FormField label="Clinical Usage Note" htmlFor="mark-in-use-notes" hint="(optional)">
        <input id="mark-in-use-notes" type="text" value={notes} placeholder="e.g., Assigned to ICU respiratory care"
          onChange={(event) => setNotes(event.target.value)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Cancel</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>Confirm In Use</button>
      </div>
    </form>
  );
}

export default MarkInUseForm;
