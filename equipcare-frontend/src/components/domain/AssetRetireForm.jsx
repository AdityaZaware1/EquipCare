import { useState } from 'react';
import ErrorMessage from '../common/ErrorMessage';
import FormField from '../common/FormField';
import * as assetService from '../../services/assetService';
import { getInputClass } from '../../utils/validators';

/**
 * "Retire Equipment" form (inside a Modal, opened from the asset details drawer).
 * Calls POST /api/inventory/assets/{assetId}/retire. Assets are never deleted, only retired.
 * The reason is optional (but recommended for the audit trail).
 *
 * Props:
 *   asset    -> the AssetResponse
 *   onSaved  -> called with the updated (retired) asset
 *   onCancel -> called when the user clicks Cancel
 */
function AssetRetireForm({ asset, onSaved, onCancel }) {
  const [reason, setReason] = useState('');
  const [reasonError, setReasonError] = useState('');
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  function handleReasonChange(event) {
    setReason(event.target.value);
    setReasonError('');
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    // An empty reason is sent as null.
    let cleanReason = reason.trim();
    if (cleanReason === '') {
      cleanReason = null;
    }

    try {
      setIsSaving(true);
      const retiredAsset = await assetService.retireAsset(asset.assetId, cleanReason);
      onSaved(retiredAsset);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setReasonError(saveError.fieldErrors.reason || '');
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="callout callout-danger">
        <span><strong>Audit Rule:</strong> Assets with history are retired, never deleted.</span>
      </div>

      <FormField label="Retirement Reason" htmlFor="retire-reason" hint="(recommended)" error={reasonError}>
        <input id="retire-reason" type="text" value={reason}
          onChange={handleReasonChange}
          className={getInputClass(reasonError)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Cancel</button>
        <button type="submit" className="btn btn-danger" disabled={isSaving}>Confirm Retirement</button>
      </div>
    </form>
  );
}

export default AssetRetireForm;
