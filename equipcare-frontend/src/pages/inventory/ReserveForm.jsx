import { useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import * as reserveService from '../../services/reserveService';
import { RECORD_STATUS, RECORD_STATUS_OPTIONS, getStatusLabel } from '../../constants/statuses';
import {
  CRITICALITY,
  CRITICALITY_OPTIONS,
  DEFAULT_RESERVE_MIN_QUANTITY,
  DEFAULT_RESERVE_PERCENTAGE,
  MAX_PERCENTAGE,
} from '../../constants/inventory';
import { getActiveItems } from '../../utils/lookups';
import { getTodayIsoDate } from '../../utils/format';
import { validateRequired, validateWholeNumber, hasNoErrors, getInputClass } from '../../utils/validators';

function buildInitialValues(reserve) {
  if (!reserve) {
    return {
      hospitalId: '',
      categoryId: '',
      modelId: '',
      minimumQuantity: String(DEFAULT_RESERVE_MIN_QUANTITY),
      reservePercentage: String(DEFAULT_RESERVE_PERCENTAGE),
      criticality: CRITICALITY.CRITICAL,
      effectiveDate: getTodayIsoDate(),
      status: RECORD_STATUS.ACTIVE,
    };
  }
  return {
    hospitalId: reserve.hospitalId,
    categoryId: reserve.categoryId,
    modelId: reserve.modelId || '',
    minimumQuantity: String(reserve.minimumQuantity),
    reservePercentage: String(reserve.reservePercentage),
    criticality: reserve.criticality,
    effectiveDate: reserve.effectiveDate || getTodayIsoDate(),
    status: reserve.status,
  };
}

function validateReserveForm(formValues) {
  return {
    hospitalId: validateRequired(formValues.hospitalId, 'Hospital'),
    categoryId: validateRequired(formValues.categoryId, 'Category'),
    minimumQuantity: validateWholeNumber(formValues.minimumQuantity, 'Minimum quantity', 1),
    reservePercentage: validateWholeNumber(formValues.reservePercentage, 'Reserve %', 0, MAX_PERCENTAGE),
    effectiveDate: validateRequired(formValues.effectiveDate, 'Effective date'),
  };
}

// The JSON body for POST/PUT /api/inventory/reserves. No model = the rule covers the whole category.
function buildReserveRequest(formValues) {
  let modelId = null;
  if (formValues.modelId) {
    modelId = formValues.modelId;
  }
  return {
    hospitalId: formValues.hospitalId,
    categoryId: formValues.categoryId,
    modelId,
    minimumQuantity: Number(formValues.minimumQuantity),
    reservePercentage: Number(formValues.reservePercentage),
    criticality: formValues.criticality,
    effectiveDate: formValues.effectiveDate,
    status: formValues.status,
  };
}

/**
 * Create / edit form for a hospital emergency reserve rule (Categories & Models page, "Hospital Reserves" tab).
 *
 * Props:
 *   reserve      -> the reserve to edit, or null to create a new one
 *   hospitalList -> hospitals (only ACTIVE ones are offered)
 *   categoryList -> categories (only ACTIVE ones are offered)
 *   modelList    -> models (only ACTIVE ones of the chosen category are offered)
 *   onSaved      -> called with the saved reserve
 *   onCancel     -> called when the user clicks Cancel
 */
function ReserveForm({ reserve, hospitalList, categoryList, modelList, onSaved, onCancel }) {
  const [formValues, setFormValues] = useState(buildInitialValues(reserve));
  const [formErrors, setFormErrors] = useState({});
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  const isEditMode = reserve !== null;

  // Models that belong to the chosen category.
  const modelsOfCategory = getActiveItems(modelList).filter((model) => model.categoryId === formValues.categoryId);

  function handleInputChange(event) {
    const { name, value } = event.target;
    setFormValues({ ...formValues, [name]: value });
    setFormErrors({ ...formErrors, [name]: '' });
  }

  // A different category means the old model choice no longer fits.
  function handleCategoryChange(event) {
    setFormValues({ ...formValues, categoryId: event.target.value, modelId: '' });
    setFormErrors({ ...formErrors, categoryId: '' });
  }

  async function saveReserve(reserveRequest) {
    if (isEditMode) {
      return reserveService.updateReserve(reserve.reserveId, reserveRequest);
    }
    return reserveService.createReserve(reserveRequest);
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const errors = validateReserveForm(formValues);
    setFormErrors(errors);
    if (!hasNoErrors(errors)) {
      return;
    }

    try {
      setIsSaving(true);
      const savedReserve = await saveReserve(buildReserveRequest(formValues));
      onSaved(savedReserve);
    } catch (error) {
      setErrorMessage(error.message);
      setFormErrors(error.fieldErrors);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="grid-form-2">
        <FormField label="Hospital" htmlFor="reserve-hospital" required error={formErrors.hospitalId}>
          <select id="reserve-hospital" name="hospitalId" value={formValues.hospitalId} onChange={handleInputChange}
            className={getInputClass(formErrors.hospitalId)}>
            <option value="">Select Hospital...</option>
            {getActiveItems(hospitalList).map((hospital) => (
              <option key={hospital.hospitalId} value={hospital.hospitalId}>{hospital.hospitalName}</option>
            ))}
          </select>
        </FormField>
        <FormField label="Category" htmlFor="reserve-category" required error={formErrors.categoryId}>
          <select id="reserve-category" name="categoryId" value={formValues.categoryId} onChange={handleCategoryChange}
            className={getInputClass(formErrors.categoryId)}>
            <option value="">Select Category...</option>
            {getActiveItems(categoryList).map((category) => (
              <option key={category.categoryId} value={category.categoryId}>{category.categoryName}</option>
            ))}
          </select>
        </FormField>
      </div>

      <FormField label="Model Scope" htmlFor="reserve-model" hint="(optional)" error={formErrors.modelId}>
        <select id="reserve-model" name="modelId" value={formValues.modelId} onChange={handleInputChange}>
          <option value="">All Models in this Category</option>
          {modelsOfCategory.map((model) => (
            <option key={model.modelId} value={model.modelId}>{model.equipmentName + ' — ' + model.modelNumber}</option>
          ))}
        </select>
      </FormField>

      <div className="grid-form-3">
        <FormField label="Min Qty" htmlFor="reserve-min-qty" required error={formErrors.minimumQuantity}>
          <input id="reserve-min-qty" type="number" min="1" name="minimumQuantity" value={formValues.minimumQuantity}
            onChange={handleInputChange} className={getInputClass(formErrors.minimumQuantity)} />
        </FormField>
        <FormField label="Reserve %" htmlFor="reserve-percentage" required error={formErrors.reservePercentage}>
          <input id="reserve-percentage" type="number" min="0" max={MAX_PERCENTAGE} name="reservePercentage"
            value={formValues.reservePercentage} onChange={handleInputChange} className={getInputClass(formErrors.reservePercentage)} />
        </FormField>
        <FormField label="Criticality" htmlFor="reserve-criticality" error={formErrors.criticality}>
          <select id="reserve-criticality" name="criticality" value={formValues.criticality} onChange={handleInputChange}>
            {CRITICALITY_OPTIONS.map((criticality) => (
              <option key={criticality} value={criticality}>{getStatusLabel(criticality)}</option>
            ))}
          </select>
        </FormField>
      </div>

      <div className="grid-form-2">
        <FormField label="Effective Date" htmlFor="reserve-effective-date" required error={formErrors.effectiveDate}>
          <input id="reserve-effective-date" type="date" name="effectiveDate" value={formValues.effectiveDate}
            onChange={handleInputChange} className={getInputClass(formErrors.effectiveDate)} />
        </FormField>
        {isEditMode && (
          <FormField label="Status" htmlFor="reserve-status">
            <select id="reserve-status" name="status" value={formValues.status} onChange={handleInputChange}>
              {RECORD_STATUS_OPTIONS.map((status) => (
                <option key={status} value={status}>{getStatusLabel(status)}</option>
              ))}
            </select>
          </FormField>
        )}
      </div>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Cancel</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>
          {isEditMode ? 'Save Changes' : 'Save Reserve Rule'}
        </button>
      </div>
    </form>
  );
}

export default ReserveForm;
