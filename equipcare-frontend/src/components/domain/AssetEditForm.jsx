import { useState } from 'react';
import ErrorMessage from '../common/ErrorMessage';
import FormField from '../common/FormField';
import * as assetService from '../../services/assetService';
import { EDITABLE_CONDITION_OPTIONS } from '../../constants/inventory';
import { getStatusLabel } from '../../constants/statuses';
import { LOCATION_LABEL_MAX_LENGTH } from '../../constants/validationRules';
import { validateRequired, hasNoErrors, getInputClass } from '../../utils/validators';

// Turns null values from the API into '' so the inputs can show them.
function toInputText(value) {
  if (value === null || value === undefined) {
    return '';
  }
  return value;
}

// Empty text is sent as null.
function toNullIfEmpty(text) {
  const cleanText = text.trim();
  if (cleanText === '') {
    return null;
  }
  return cleanText;
}

/**
 * "Edit Location / Condition" form for one asset (inside a Modal, opened from the asset details drawer).
 * Calls PUT /api/inventory/assets/{assetId}.
 *
 * Props:
 *   asset    -> the AssetResponse being edited
 *   onSaved  -> called with the updated asset
 *   onCancel -> called when the user clicks Cancel
 */
function AssetEditForm({ asset, onSaved, onCancel }) {
  const [formValues, setFormValues] = useState({
    locationLabel: toInputText(asset.locationLabel),
    condition: asset.condition,
    supplierName: toInputText(asset.supplierName),
    invoiceReference: toInputText(asset.invoiceReference),
    warrantyExpiryDate: toInputText(asset.warrantyExpiryDate),
  });
  const [formErrors, setFormErrors] = useState({});
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  function handleInputChange(event) {
    const { name, value } = event.target;
    setFormValues({ ...formValues, [name]: value });
    setFormErrors({ ...formErrors, [name]: '' });
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const errors = { locationLabel: validateRequired(formValues.locationLabel, 'Physical location') };
    setFormErrors(errors);
    if (!hasNoErrors(errors)) {
      return;
    }

    const changes = {
      locationLabel: formValues.locationLabel.trim(),
      condition: formValues.condition,
      supplierName: toNullIfEmpty(formValues.supplierName),
      invoiceReference: toNullIfEmpty(formValues.invoiceReference),
      warrantyExpiryDate: toNullIfEmpty(formValues.warrantyExpiryDate),
    };

    try {
      setIsSaving(true);
      const updatedAsset = await assetService.updateAsset(asset.assetId, changes);
      onSaved(updatedAsset);
    } catch (error) {
      setErrorMessage(error.message);
      setFormErrors(error.fieldErrors);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <FormField label="Physical Location / Room" htmlFor="asset-edit-location" required error={formErrors.locationLabel}>
        <input id="asset-edit-location" type="text" name="locationLabel" value={formValues.locationLabel} maxLength={LOCATION_LABEL_MAX_LENGTH}
          onChange={handleInputChange} className={getInputClass(formErrors.locationLabel)} />
      </FormField>

      <FormField label="Equipment Condition" htmlFor="asset-edit-condition" error={formErrors.condition}>
        <select id="asset-edit-condition" name="condition" value={formValues.condition} onChange={handleInputChange}>
          {EDITABLE_CONDITION_OPTIONS.map((condition) => (
            <option key={condition} value={condition}>{getStatusLabel(condition)}</option>
          ))}
        </select>
      </FormField>

      <div className="grid-form-2">
        <FormField label="Supplier" htmlFor="asset-edit-supplier" error={formErrors.supplierName}>
          <input id="asset-edit-supplier" type="text" name="supplierName" value={formValues.supplierName}
            onChange={handleInputChange} className={getInputClass(formErrors.supplierName)} />
        </FormField>
        <FormField label="Invoice / PO Reference" htmlFor="asset-edit-invoice" error={formErrors.invoiceReference}>
          <input id="asset-edit-invoice" type="text" name="invoiceReference" value={formValues.invoiceReference}
            onChange={handleInputChange} className={getInputClass(formErrors.invoiceReference)} />
        </FormField>
      </div>

      <FormField label="Warranty Expiry" htmlFor="asset-edit-warranty" error={formErrors.warrantyExpiryDate}>
        <input id="asset-edit-warranty" type="date" name="warrantyExpiryDate" value={formValues.warrantyExpiryDate}
          onChange={handleInputChange} className={getInputClass(formErrors.warrantyExpiryDate)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Cancel</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>Save Changes</button>
      </div>
    </form>
  );
}

export default AssetEditForm;
