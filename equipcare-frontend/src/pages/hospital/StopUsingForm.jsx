import { useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import * as assetService from '../../services/assetService';
import { RELEASE_OPTIONS, USAGE_ACTIONS } from '../../constants/inventory';

// Empty text is sent as null.
function textOrNull(text) {
  const cleanText = text.trim();
  if (cleanText === '') {
    return null;
  }
  return cleanText;
}

/**
 * "Stop Using Equipment" form (inside a Modal on My Hospital Inventory).
 * The manager chooses: back to AVAILABLE, or send to the cleaner for sanitization.
 * Calls POST /api/inventory/assets/{assetId}/usage with RELEASE_AVAILABLE or RELEASE_FOR_SANITIZATION.
 *
 * Props:
 *   asset    -> the AssetResponse
 *   onSaved  -> called with (updatedAsset, chosenAction)
 *   onCancel -> called when the user clicks Cancel
 */
function StopUsingForm({ asset, onSaved, onCancel }) {
  const [action, setAction] = useState(USAGE_ACTIONS.RELEASE_AVAILABLE);
  const [returnLocation, setReturnLocation] = useState('');
  const [notes, setNotes] = useState('');
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    try {
      setIsSaving(true);
      const updatedAsset = await assetService.setAssetUsage(asset.assetId, {
        action,
        wardLocation: textOrNull(returnLocation),
        notes: notes.trim(),
      });
      onSaved(updatedAsset, action);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="callout callout-teal">
        <span>
          End local usage of <strong>{asset.equipmentName}</strong>. Choose whether it goes directly back to
          <strong> AVAILABLE</strong> or to <strong>Cleaner Sanitization</strong> after patient contact.
        </span>
      </div>

      <FormField label="Post-Use Disposition" htmlFor="stop-using-action" required>
        <select id="stop-using-action" value={action} onChange={(event) => setAction(event.target.value)}>
          {RELEASE_OPTIONS.map((option) => (
            <option key={option.value} value={option.value}>{option.label}</option>
          ))}
        </select>
      </FormField>

      <FormField label="Return Staging / Storage Bay" htmlFor="stop-using-location" hint="(optional)">
        <input id="stop-using-location" type="text" value={returnLocation} placeholder="e.g., Emergency Reserve Bay"
          onChange={(event) => setReturnLocation(event.target.value)} />
      </FormField>

      <FormField label="Notes" htmlFor="stop-using-notes" hint="(optional)">
        <input id="stop-using-notes" type="text" value={notes} placeholder="e.g., Patient discharged / standby release"
          onChange={(event) => setNotes(event.target.value)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Cancel</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>Confirm Release</button>
      </div>
    </form>
  );
}

export default StopUsingForm;
