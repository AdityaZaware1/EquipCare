import { useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import * as settingsService from '../../services/settingsService';
import { POOL_RATIO_TOTAL, MIN_CALIBRATION_WARNING_DAYS, MIN_NAME_LENGTH } from '../../constants/validationRules';
import {
  validateRequired,
  validateRequiredText,
  validateWholeNumber,
  hasNoErrors,
  getInputClass,
} from '../../utils/validators';

// Each pool ratio is a percentage between 0 and 100.
const MIN_POOL_RATIO = 0;

// Number fields are kept as text while typing, and turned into numbers when saving.
function buildInitialValues(settings) {
  return {
    organizationName: settings.organizationName || '',
    ownershipModel: settings.ownershipModel || '',
    externalRentalEnabled: Boolean(settings.externalRentalEnabled),
    autoReturnOnTransfer: Boolean(settings.autoReturnOnTransfer),
    calibrationWarningDays: String(settings.calibrationWarningDays),
    poolRatioFixedReserve: String(settings.poolRatioFixedReserve),
    poolRatioInternalSharing: String(settings.poolRatioInternalSharing),
    poolRatioRental: String(settings.poolRatioRental),
    costAllocationPolicy: settings.costAllocationPolicy || '',
    centralStorageName: settings.centralStorageName || '',
  };
}

function getPoolRatioSum(formValues) {
  return (
    Number(formValues.poolRatioFixedReserve) +
    Number(formValues.poolRatioInternalSharing) +
    Number(formValues.poolRatioRental)
  );
}

function validatePolicyForm(formValues) {
  const errors = {
    organizationName: validateRequiredText(formValues.organizationName, 'Organization name', MIN_NAME_LENGTH),
    ownershipModel: validateRequired(formValues.ownershipModel, 'Ownership model'),
    calibrationWarningDays: validateWholeNumber(formValues.calibrationWarningDays, 'Calibration warning days', MIN_CALIBRATION_WARNING_DAYS),
    poolRatioFixedReserve: validateWholeNumber(formValues.poolRatioFixedReserve, 'Fixed reserve %', MIN_POOL_RATIO, POOL_RATIO_TOTAL),
    poolRatioInternalSharing: validateWholeNumber(formValues.poolRatioInternalSharing, 'Internal sharing %', MIN_POOL_RATIO, POOL_RATIO_TOTAL),
    poolRatioRental: validateWholeNumber(formValues.poolRatioRental, 'Rental pool %', MIN_POOL_RATIO, POOL_RATIO_TOTAL),
    costAllocationPolicy: validateRequired(formValues.costAllocationPolicy, 'Cost allocation policy'),
    centralStorageName: validateRequired(formValues.centralStorageName, 'Central storage name'),
    poolRatioTotal: '',
  };
  if (getPoolRatioSum(formValues) !== POOL_RATIO_TOTAL) {
    errors.poolRatioTotal = 'The three pool ratios must add up to ' + POOL_RATIO_TOTAL + '%.';
  }
  return errors;
}

// The JSON body for PUT /api/org/settings.
function buildSettingsRequest(formValues) {
  return {
    organizationName: formValues.organizationName.trim(),
    ownershipModel: formValues.ownershipModel.trim(),
    externalRentalEnabled: formValues.externalRentalEnabled,
    autoReturnOnTransfer: formValues.autoReturnOnTransfer,
    calibrationWarningDays: Number(formValues.calibrationWarningDays),
    poolRatioFixedReserve: Number(formValues.poolRatioFixedReserve),
    poolRatioInternalSharing: Number(formValues.poolRatioInternalSharing),
    poolRatioRental: Number(formValues.poolRatioRental),
    costAllocationPolicy: formValues.costAllocationPolicy.trim(),
    centralStorageName: formValues.centralStorageName.trim(),
  };
}

/**
 * Edit form for the platform policies (system settings). Shown in a Modal on the Policies page.
 *
 * Props:
 *   settings -> the current settings from the API
 *   onSaved  -> called with the saved settings after the API call succeeds
 *   onCancel -> called when the user clicks Cancel
 */
function PolicyForm({ settings, onSaved, onCancel }) {
  const [formValues, setFormValues] = useState(buildInitialValues(settings));
  const [formErrors, setFormErrors] = useState({});
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  function handleInputChange(event) {
    const { name, value } = event.target;
    setFormValues({ ...formValues, [name]: value });
    setFormErrors({ ...formErrors, [name]: '', poolRatioTotal: '' });
  }

  function handleCheckboxChange(event) {
    const { name, checked } = event.target;
    setFormValues({ ...formValues, [name]: checked });
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const errors = validatePolicyForm(formValues);
    setFormErrors(errors);
    if (!hasNoErrors(errors)) {
      return;
    }

    try {
      setIsSaving(true);
      const savedSettings = await settingsService.updateSettings(buildSettingsRequest(formValues));
      onSaved(savedSettings);
    } catch (error) {
      setErrorMessage(error.message);
      setFormErrors(error.fieldErrors);
      setIsSaving(false);
    }
  }

  const poolRatioSum = getPoolRatioSum(formValues);

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="grid-form-2">
        <FormField label="Organization Name" htmlFor="policy-org-name" required error={formErrors.organizationName}>
          <input id="policy-org-name" type="text" name="organizationName" value={formValues.organizationName}
            onChange={handleInputChange} className={getInputClass(formErrors.organizationName)} />
        </FormField>
        <FormField label="Ownership Model" htmlFor="policy-ownership" required error={formErrors.ownershipModel}>
          <input id="policy-ownership" type="text" name="ownershipModel" value={formValues.ownershipModel}
            onChange={handleInputChange} className={getInputClass(formErrors.ownershipModel)} />
        </FormField>
      </div>

      <div className="grid-form-2">
        <FormField label="Cost Allocation Policy" htmlFor="policy-cost" required error={formErrors.costAllocationPolicy}>
          <input id="policy-cost" type="text" name="costAllocationPolicy" value={formValues.costAllocationPolicy}
            onChange={handleInputChange} className={getInputClass(formErrors.costAllocationPolicy)} />
        </FormField>
        <FormField label="Central Storage Name" htmlFor="policy-storage" required error={formErrors.centralStorageName}>
          <input id="policy-storage" type="text" name="centralStorageName" value={formValues.centralStorageName}
            onChange={handleInputChange} className={getInputClass(formErrors.centralStorageName)} />
        </FormField>
      </div>

      <FormField label="Calibration Warning Window (days)" htmlFor="policy-calibration" required error={formErrors.calibrationWarningDays}>
        <input id="policy-calibration" type="number" name="calibrationWarningDays" min={MIN_CALIBRATION_WARNING_DAYS}
          value={formValues.calibrationWarningDays} onChange={handleInputChange} className={getInputClass(formErrors.calibrationWarningDays)} />
      </FormField>

      <div className="grid-form-3">
        <FormField label="Fixed Reserve %" htmlFor="policy-ratio-fixed" required error={formErrors.poolRatioFixedReserve}>
          <input id="policy-ratio-fixed" type="number" name="poolRatioFixedReserve" min={MIN_POOL_RATIO} max={POOL_RATIO_TOTAL}
            value={formValues.poolRatioFixedReserve} onChange={handleInputChange} className={getInputClass(formErrors.poolRatioFixedReserve)} />
        </FormField>
        <FormField label="Internal Sharing %" htmlFor="policy-ratio-sharing" required error={formErrors.poolRatioInternalSharing}>
          <input id="policy-ratio-sharing" type="number" name="poolRatioInternalSharing" min={MIN_POOL_RATIO} max={POOL_RATIO_TOTAL}
            value={formValues.poolRatioInternalSharing} onChange={handleInputChange} className={getInputClass(formErrors.poolRatioInternalSharing)} />
        </FormField>
        <FormField label="Rental Pool %" htmlFor="policy-ratio-rental" required error={formErrors.poolRatioRental}>
          <input id="policy-ratio-rental" type="number" name="poolRatioRental" min={MIN_POOL_RATIO} max={POOL_RATIO_TOTAL}
            value={formValues.poolRatioRental} onChange={handleInputChange} className={getInputClass(formErrors.poolRatioRental)} />
        </FormField>
      </div>
      <div className="small-text muted-text">
        Pool ratio total: <strong>{poolRatioSum}%</strong> (must be {POOL_RATIO_TOTAL}%)
      </div>
      {formErrors.poolRatioTotal && <div className="field-error">{formErrors.poolRatioTotal}</div>}

      <label className="checkbox-row">
        <input type="checkbox" name="externalRentalEnabled" checked={formValues.externalRentalEnabled} onChange={handleCheckboxChange} />
        <span>External Rental Marketplace enabled</span>
      </label>
      <label className="checkbox-row">
        <input type="checkbox" name="autoReturnOnTransfer" checked={formValues.autoReturnOnTransfer} onChange={handleCheckboxChange} />
        <span>Auto-Return on Transfer</span>
      </label>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>
          Cancel
        </button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>
          Save Policies
        </button>
      </div>
    </form>
  );
}

export default PolicyForm;
