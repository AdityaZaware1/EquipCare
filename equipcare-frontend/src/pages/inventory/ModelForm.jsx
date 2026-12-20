import { useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import * as modelService from '../../services/modelService';
import { RECORD_STATUS, RECORD_STATUS_OPTIONS, getStatusLabel } from '../../constants/statuses';
import { DEFAULT_LIFESPAN_YEARS, MIN_INTERVAL_DAYS } from '../../constants/inventory';
import { findById, getActiveItems } from '../../utils/lookups';
import { validateRequired, validateWholeNumber, hasNoErrors, getInputClass } from '../../utils/validators';

// Numbers can be null in the API; inputs need text.
function numberToText(value) {
  if (value === null || value === undefined) {
    return '';
  }
  return String(value);
}

// Interval text copied from a category, so a new model starts with the category's defaults.
function getCategoryIntervals(categoryList, categoryId) {
  const category = findById(categoryList, 'categoryId', categoryId);
  if (!category) {
    return { maintenanceDays: '', calibrationDays: '' };
  }
  return {
    maintenanceDays: numberToText(category.defaultMaintenanceIntervalDays),
    calibrationDays: numberToText(category.defaultCalibrationIntervalDays),
  };
}

function buildInitialValues(model, categoryList) {
  if (!model) {
    return {
      categoryId: '',
      equipmentName: '',
      manufacturer: '',
      modelNumber: '',
      description: '',
      specifications: '',
      defaultLifespanYears: String(DEFAULT_LIFESPAN_YEARS),
      defaultMaintenanceIntervalDays: '',
      defaultCalibrationIntervalDays: '',
      status: RECORD_STATUS.ACTIVE,
    };
  }
  // Keep the model's category in the list even if it was deactivated later.
  const categoryExists = findById(categoryList, 'categoryId', model.categoryId) !== null;
  return {
    categoryId: categoryExists ? model.categoryId : '',
    equipmentName: model.equipmentName,
    manufacturer: model.manufacturer,
    modelNumber: model.modelNumber,
    description: model.description || '',
    specifications: model.specifications || '',
    defaultLifespanYears: numberToText(model.defaultLifespanYears),
    defaultMaintenanceIntervalDays: numberToText(model.defaultMaintenanceIntervalDays),
    defaultCalibrationIntervalDays: numberToText(model.defaultCalibrationIntervalDays),
    status: model.status,
  };
}

// Calibration interval is optional (some equipment never needs calibration).
function validateOptionalInterval(text, fieldLabel) {
  if (text.trim() === '') {
    return '';
  }
  return validateWholeNumber(text, fieldLabel, MIN_INTERVAL_DAYS);
}

function validateModelForm(formValues) {
  return {
    categoryId: validateRequired(formValues.categoryId, 'Category'),
    equipmentName: validateRequired(formValues.equipmentName, 'Equipment name'),
    manufacturer: validateRequired(formValues.manufacturer, 'Manufacturer'),
    modelNumber: validateRequired(formValues.modelNumber, 'Model number'),
    defaultLifespanYears: validateWholeNumber(formValues.defaultLifespanYears, 'Lifespan', 1),
    defaultMaintenanceIntervalDays: validateWholeNumber(formValues.defaultMaintenanceIntervalDays, 'Maintenance interval', MIN_INTERVAL_DAYS),
    defaultCalibrationIntervalDays: validateOptionalInterval(formValues.defaultCalibrationIntervalDays, 'Calibration interval'),
  };
}

function textToNumberOrNull(text) {
  if (text.trim() === '') {
    return null;
  }
  return Number(text);
}

// The JSON body for POST/PUT /api/inventory/models.
function buildModelRequest(formValues) {
  return {
    categoryId: formValues.categoryId,
    equipmentName: formValues.equipmentName.trim(),
    manufacturer: formValues.manufacturer.trim(),
    modelNumber: formValues.modelNumber.trim(),
    description: formValues.description.trim(),
    specifications: formValues.specifications.trim(),
    defaultLifespanYears: Number(formValues.defaultLifespanYears),
    defaultMaintenanceIntervalDays: Number(formValues.defaultMaintenanceIntervalDays),
    defaultCalibrationIntervalDays: textToNumberOrNull(formValues.defaultCalibrationIntervalDays),
    status: formValues.status,
  };
}

/**
 * Create / edit form for an equipment model.
 * Used on the Categories & Models page and as the inline "+ New Model" modal on the Add Equipment page.
 *
 * Props:
 *   model        -> the model to edit, or null to create a new one
 *   categoryList -> all categories (only ACTIVE ones can be picked)
 *   onSaved      -> called with the saved model
 *   onCancel     -> called when the user clicks Cancel
 */
function ModelForm({ model, categoryList, onSaved, onCancel }) {
  const activeCategories = getActiveItems(categoryList);

  const [formValues, setFormValues] = useState(buildInitialValues(model, activeCategories));
  const [formErrors, setFormErrors] = useState({});
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  const isEditMode = model !== null;

  function handleInputChange(event) {
    const { name, value } = event.target;
    setFormValues({ ...formValues, [name]: value });
    setFormErrors({ ...formErrors, [name]: '' });
  }

  // A new model takes the default intervals of the chosen category (the user can still change them).
  function handleCategoryChange(event) {
    const categoryId = event.target.value;
    const newValues = { ...formValues, categoryId };
    if (!isEditMode) {
      const intervals = getCategoryIntervals(activeCategories, categoryId);
      newValues.defaultMaintenanceIntervalDays = intervals.maintenanceDays;
      newValues.defaultCalibrationIntervalDays = intervals.calibrationDays;
    }
    setFormValues(newValues);
    setFormErrors({ ...formErrors, categoryId: '' });
  }

  async function saveModel(modelRequest) {
    if (isEditMode) {
      return modelService.updateModel(model.modelId, modelRequest);
    }
    return modelService.createModel(modelRequest);
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const errors = validateModelForm(formValues);
    setFormErrors(errors);
    if (!hasNoErrors(errors)) {
      return;
    }

    try {
      setIsSaving(true);
      const savedModel = await saveModel(buildModelRequest(formValues));
      onSaved(savedModel);
    } catch (error) {
      setErrorMessage(error.message);
      setFormErrors(error.fieldErrors);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <FormField label="Category" htmlFor="model-category" required error={formErrors.categoryId}>
        <select id="model-category" name="categoryId" value={formValues.categoryId} onChange={handleCategoryChange}
          className={getInputClass(formErrors.categoryId)}>
          <option value="">Select Category...</option>
          {activeCategories.map((category) => (
            <option key={category.categoryId} value={category.categoryId}>
              {category.categoryName + ' (' + category.categoryCode + ')'}
            </option>
          ))}
        </select>
      </FormField>

      <div className="grid-form-2">
        <FormField label="Equipment Name" htmlFor="model-name" required error={formErrors.equipmentName}>
          <input id="model-name" type="text" name="equipmentName" value={formValues.equipmentName}
            onChange={handleInputChange} className={getInputClass(formErrors.equipmentName)} />
        </FormField>
        <FormField label="Manufacturer" htmlFor="model-manufacturer" required error={formErrors.manufacturer}>
          <input id="model-manufacturer" type="text" name="manufacturer" value={formValues.manufacturer}
            onChange={handleInputChange} className={getInputClass(formErrors.manufacturer)} />
        </FormField>
      </div>

      <div className="grid-form-2">
        <FormField label="Model Number" htmlFor="model-number" required error={formErrors.modelNumber}>
          <input id="model-number" type="text" name="modelNumber" value={formValues.modelNumber}
            onChange={handleInputChange} className={getInputClass(formErrors.modelNumber)} />
        </FormField>
        <FormField label="Default Lifespan (Yrs)" htmlFor="model-lifespan" required error={formErrors.defaultLifespanYears}>
          <input id="model-lifespan" type="number" min="1" name="defaultLifespanYears" value={formValues.defaultLifespanYears}
            onChange={handleInputChange} className={getInputClass(formErrors.defaultLifespanYears)} />
        </FormField>
      </div>

      <div className="grid-form-2">
        <FormField label="Maint Interval (Days)" htmlFor="model-maint-days" required error={formErrors.defaultMaintenanceIntervalDays}>
          <input id="model-maint-days" type="number" min={MIN_INTERVAL_DAYS} name="defaultMaintenanceIntervalDays"
            value={formValues.defaultMaintenanceIntervalDays} onChange={handleInputChange}
            className={getInputClass(formErrors.defaultMaintenanceIntervalDays)} />
        </FormField>
        <FormField label="Cal Interval (Days)" htmlFor="model-cal-days" hint="(empty = not applicable)" error={formErrors.defaultCalibrationIntervalDays}>
          <input id="model-cal-days" type="number" min={MIN_INTERVAL_DAYS} name="defaultCalibrationIntervalDays"
            value={formValues.defaultCalibrationIntervalDays} onChange={handleInputChange}
            className={getInputClass(formErrors.defaultCalibrationIntervalDays)} />
        </FormField>
      </div>

      <FormField label="Specifications" htmlFor="model-specifications" error={formErrors.specifications}>
        <input id="model-specifications" type="text" name="specifications" value={formValues.specifications}
          onChange={handleInputChange} className={getInputClass(formErrors.specifications)} />
      </FormField>

      <FormField label="Description" htmlFor="model-description" error={formErrors.description}>
        <input id="model-description" type="text" name="description" value={formValues.description}
          onChange={handleInputChange} className={getInputClass(formErrors.description)} />
      </FormField>

      {isEditMode && (
        <FormField label="Status" htmlFor="model-status">
          <select id="model-status" name="status" value={formValues.status} onChange={handleInputChange}>
            {RECORD_STATUS_OPTIONS.map((status) => (
              <option key={status} value={status}>{getStatusLabel(status)}</option>
            ))}
          </select>
        </FormField>
      )}

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Cancel</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>
          {isEditMode ? 'Save Changes' : 'Save Model'}
        </button>
      </div>
    </form>
  );
}

export default ModelForm;
