import { useState } from 'react';
import ErrorMessage from '../common/ErrorMessage';
import FormField from '../common/FormField';
import * as assetService from '../../services/assetService';
import { POOL_TYPES, POOL_TYPE_OPTIONS } from '../../constants/inventory';
import { getStatusLabel } from '../../constants/statuses';
import { getActiveItems } from '../../utils/lookups';
import { validateRequired, hasNoErrors, getInputClass } from '../../utils/validators';

// The hospital picked at the start: the current reserve hospital, else the hospital that holds the asset.
function getStartingHospitalId(asset) {
  if (asset.designatedReserveHospitalId) {
    return asset.designatedReserveHospitalId;
  }
  if (asset.currentHospitalId) {
    return asset.currentHospitalId;
  }
  return '';
}

function validateReclassifyForm(formValues) {
  let hospitalError = '';
  if (formValues.poolType === POOL_TYPES.FIXED_RESERVE) {
    hospitalError = validateRequired(formValues.designatedReserveHospitalId, 'Reserve hospital');
  }
  return {
    designatedReserveHospitalId: hospitalError,
    reason: validateRequired(formValues.reason, 'Justification'),
  };
}

/**
 * "Reclassify Pool / Reserve" form (inside a Modal, opened from the asset details drawer).
 * Calls POST /api/inventory/assets/{assetId}/reclassify. The server checks the business rules
 * (for example: not allowed while the asset is in transit) and we show its message.
 *
 * Props:
 *   asset        -> the AssetResponse
 *   hospitalList -> all hospitals (only ACTIVE ones are offered)
 *   onSaved      -> called with the updated asset
 *   onCancel     -> called when the user clicks Cancel
 */
function AssetReclassifyForm({ asset, hospitalList, onSaved, onCancel }) {
  const [formValues, setFormValues] = useState({
    poolType: asset.poolType,
    designatedReserveHospitalId: getStartingHospitalId(asset),
    reason: '',
  });
  const [formErrors, setFormErrors] = useState({});
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  const isFixedReserve = formValues.poolType === POOL_TYPES.FIXED_RESERVE;

  function handleInputChange(event) {
    const { name, value } = event.target;
    setFormValues({ ...formValues, [name]: value });
    setFormErrors({ ...formErrors, [name]: '' });
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const errors = validateReclassifyForm(formValues);
    setFormErrors(errors);
    if (!hasNoErrors(errors)) {
      return;
    }

    // A reserve hospital only makes sense for the Fixed Reserve pool.
    let reserveHospitalId = null;
    if (isFixedReserve) {
      reserveHospitalId = formValues.designatedReserveHospitalId;
    }

    try {
      setIsSaving(true);
      const updatedAsset = await assetService.reclassifyAsset(asset.assetId, {
        poolType: formValues.poolType,
        designatedReserveHospitalId: reserveHospitalId,
        reason: formValues.reason.trim(),
      });
      onSaved(updatedAsset);
    } catch (error) {
      setErrorMessage(error.message);
      setFormErrors(error.fieldErrors);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <FormField label="Target Pool Classification" htmlFor="reclassify-pool" error={formErrors.poolType}>
        <select id="reclassify-pool" name="poolType" value={formValues.poolType} onChange={handleInputChange}>
          {POOL_TYPE_OPTIONS.map((poolType) => (
            <option key={poolType} value={poolType}>{getStatusLabel(poolType)}</option>
          ))}
        </select>
      </FormField>

      {isFixedReserve && (
        <FormField label="Designated Reserve Hospital" htmlFor="reclassify-hospital" required
          error={formErrors.designatedReserveHospitalId}>
          <select id="reclassify-hospital" name="designatedReserveHospitalId" value={formValues.designatedReserveHospitalId}
            onChange={handleInputChange} className={getInputClass(formErrors.designatedReserveHospitalId)}>
            <option value="">-- Select Hospital --</option>
            {getActiveItems(hospitalList).map((hospital) => (
              <option key={hospital.hospitalId} value={hospital.hospitalId}>{hospital.hospitalName}</option>
            ))}
          </select>
        </FormField>
      )}

      <FormField label="Justification" htmlFor="reclassify-reason" required error={formErrors.reason}>
        <input id="reclassify-reason" type="text" name="reason" value={formValues.reason}
          placeholder="e.g. Rebalanced branch sharing surplus"
          onChange={handleInputChange} className={getInputClass(formErrors.reason)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Cancel</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>Confirm Reclassification</button>
      </div>
    </form>
  );
}

export default AssetReclassifyForm;
