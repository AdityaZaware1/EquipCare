import { useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import * as categoryService from '../../services/categoryService';
import { RECORD_STATUS, RECORD_STATUS_OPTIONS, getStatusLabel } from '../../constants/statuses';
import {
  CATEGORY_CODE_MAX_LENGTH,
  CATEGORY_CODE_PATTERN,
  DEFAULT_CALIBRATION_INTERVAL_DAYS,
  DEFAULT_MAINTENANCE_INTERVAL_DAYS,
  DEFAULT_POOL_SPLIT,
  MAX_PERCENTAGE,
  MIN_CATEGORY_INTERVAL_DAYS,
} from '../../constants/inventory';
import { MIN_NAME_LENGTH, POOL_RATIO_TOTAL } from '../../constants/validationRules';
import { validateRequiredText, validateWholeNumber, hasNoErrors, getInputClass } from '../../utils/validators';
import './InventoryForms.css';

// Form values for a new category, or for editing an existing one (numbers as text for the inputs).
function buildInitialValues(category) {
  if (!category) {
    return {
      categoryName: '',
      categoryCode: '',
      description: '',
      maintenanceApplicable: true,
      calibrationApplicable: true,
      defaultMaintenanceIntervalDays: String(DEFAULT_MAINTENANCE_INTERVAL_DAYS),
      defaultCalibrationIntervalDays: String(DEFAULT_CALIBRATION_INTERVAL_DAYS),
      poolSplitFixedPct: String(DEFAULT_POOL_SPLIT.fixed),
      poolSplitSharingPct: String(DEFAULT_POOL_SPLIT.sharing),
      poolSplitRentalPct: String(DEFAULT_POOL_SPLIT.rental),
      status: RECORD_STATUS.ACTIVE,
    };
  }
  return {
    categoryName: category.categoryName,
    categoryCode: category.categoryCode,
    description: category.description || '',
    maintenanceApplicable: category.maintenanceApplicable,
    calibrationApplicable: category.calibrationApplicable,
    defaultMaintenanceIntervalDays: String(category.defaultMaintenanceIntervalDays),
    defaultCalibrationIntervalDays: String(category.defaultCalibrationIntervalDays),
    poolSplitFixedPct: String(category.poolSplitFixedPct),
    poolSplitSharingPct: String(category.poolSplitSharingPct),
    poolSplitRentalPct: String(category.poolSplitRentalPct),
    status: category.status,
  };
}

function validateCategoryCode(code) {
  if (!CATEGORY_CODE_PATTERN.test(code.trim())) {
    return 'Code must be 2 to 5 letters (for example VNT).';
  }
  return '';
}

function validatePoolSplitTotal(formValues) {
  const total =
    Number(formValues.poolSplitFixedPct) + Number(formValues.poolSplitSharingPct) + Number(formValues.poolSplitRentalPct);
  if (total !== POOL_RATIO_TOTAL) {
    return 'The three pool percentages must add up to ' + POOL_RATIO_TOTAL + ' (now ' + total + ').';
  }
  return '';
}

function validateCategoryForm(formValues) {
  const errors = {
    categoryName: validateRequiredText(formValues.categoryName, 'Category name', MIN_NAME_LENGTH),
    categoryCode: validateCategoryCode(formValues.categoryCode),
    defaultMaintenanceIntervalDays: validateWholeNumber(formValues.defaultMaintenanceIntervalDays, 'Maintenance interval', MIN_CATEGORY_INTERVAL_DAYS),
    defaultCalibrationIntervalDays: validateWholeNumber(formValues.defaultCalibrationIntervalDays, 'Calibration interval', MIN_CATEGORY_INTERVAL_DAYS),
    poolSplitFixedPct: validateWholeNumber(formValues.poolSplitFixedPct, 'Fixed %', 0, MAX_PERCENTAGE),
    poolSplitSharingPct: validateWholeNumber(formValues.poolSplitSharingPct, 'Sharing %', 0, MAX_PERCENTAGE),
    poolSplitRentalPct: validateWholeNumber(formValues.poolSplitRentalPct, 'Rental %', 0, MAX_PERCENTAGE),
  };
  // Only check the total when each number on its own is fine.
  if (!errors.poolSplitFixedPct && !errors.poolSplitSharingPct && !errors.poolSplitRentalPct) {
    errors.poolSplitTotal = validatePoolSplitTotal(formValues);
  }
  return errors;
}

// The JSON body for POST/PUT /api/inventory/categories.
function buildCategoryRequest(formValues) {
  return {
    categoryName: formValues.categoryName.trim(),
    categoryCode: formValues.categoryCode.trim().toUpperCase(),
    description: formValues.description.trim(),
    maintenanceApplicable: formValues.maintenanceApplicable,
    calibrationApplicable: formValues.calibrationApplicable,
    defaultMaintenanceIntervalDays: Number(formValues.defaultMaintenanceIntervalDays),
    defaultCalibrationIntervalDays: Number(formValues.defaultCalibrationIntervalDays),
    poolSplitFixedPct: Number(formValues.poolSplitFixedPct),
    poolSplitSharingPct: Number(formValues.poolSplitSharingPct),
    poolSplitRentalPct: Number(formValues.poolSplitRentalPct),
    status: formValues.status,
  };
}

/**
 * Create / edit form for an equipment category.
 * Used on the Categories & Models page and as the inline "+ New Category" modal on the Add Equipment page.
 *
 * Props:
 *   category -> the category to edit, or null to create a new one
 *   onSaved  -> called with the saved category
 *   onCancel -> called when the user clicks Cancel
 */
function CategoryForm({ category, onSaved, onCancel }) {
  const [formValues, setFormValues] = useState(buildInitialValues(category));
  const [formErrors, setFormErrors] = useState({});
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  const isEditMode = category !== null;

  function handleInputChange(event) {
    const { name, value } = event.target;
    setFormValues({ ...formValues, [name]: value });
    setFormErrors({ ...formErrors, [name]: '', poolSplitTotal: '' });
  }

  function handleCheckboxChange(event) {
    const { name, checked } = event.target;
    setFormValues({ ...formValues, [name]: checked });
  }

  async function saveCategory(categoryRequest) {
    if (isEditMode) {
      return categoryService.updateCategory(category.categoryId, categoryRequest);
    }
    return categoryService.createCategory(categoryRequest);
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const errors = validateCategoryForm(formValues);
    setFormErrors(errors);
    if (!hasNoErrors(errors)) {
      return;
    }

    try {
      setIsSaving(true);
      const savedCategory = await saveCategory(buildCategoryRequest(formValues));
      onSaved(savedCategory);
    } catch (error) {
      setErrorMessage(error.message);
      setFormErrors(error.fieldErrors);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="grid-form-2">
        <FormField label="Category Name" htmlFor="category-name" required error={formErrors.categoryName}>
          <input id="category-name" type="text" name="categoryName" value={formValues.categoryName}
            placeholder="e.g. Dialysis Systems" onChange={handleInputChange} className={getInputClass(formErrors.categoryName)} />
        </FormField>
        <FormField label="Short Code" htmlFor="category-code" required hint="(2–5 letters, used in asset IDs)" error={formErrors.categoryCode}>
          <input id="category-code" type="text" name="categoryCode" value={formValues.categoryCode} maxLength={CATEGORY_CODE_MAX_LENGTH}
            placeholder="DLY" onChange={handleInputChange} className={getInputClass(formErrors.categoryCode) + ' category-form-code-input'} />
        </FormField>
      </div>

      <FormField label="Description" htmlFor="category-description" error={formErrors.description}>
        <input id="category-description" type="text" name="description" value={formValues.description}
          onChange={handleInputChange} className={getInputClass(formErrors.description)} />
      </FormField>

      <div className="grid-form-2">
        <label className="checkbox-row">
          <input type="checkbox" name="maintenanceApplicable" checked={formValues.maintenanceApplicable} onChange={handleCheckboxChange} />
          Maintenance applicable
        </label>
        <label className="checkbox-row">
          <input type="checkbox" name="calibrationApplicable" checked={formValues.calibrationApplicable} onChange={handleCheckboxChange} />
          Calibration applicable
        </label>
      </div>

      <div className="grid-form-2">
        <FormField label="Maint Interval (Days)" htmlFor="category-maint-days" required hint="(0 = not applicable)" error={formErrors.defaultMaintenanceIntervalDays}>
          <input id="category-maint-days" type="number" min={MIN_CATEGORY_INTERVAL_DAYS} name="defaultMaintenanceIntervalDays"
            value={formValues.defaultMaintenanceIntervalDays} onChange={handleInputChange}
            className={getInputClass(formErrors.defaultMaintenanceIntervalDays)} />
        </FormField>
        <FormField label="Cal Interval (Days)" htmlFor="category-cal-days" required hint="(0 = not applicable)" error={formErrors.defaultCalibrationIntervalDays}>
          <input id="category-cal-days" type="number" min={MIN_CATEGORY_INTERVAL_DAYS} name="defaultCalibrationIntervalDays"
            value={formValues.defaultCalibrationIntervalDays} onChange={handleInputChange}
            className={getInputClass(formErrors.defaultCalibrationIntervalDays)} />
        </FormField>
      </div>

      <div className="grid-form-3">
        <FormField label="Fixed Reserve %" htmlFor="category-split-fixed" required error={formErrors.poolSplitFixedPct}>
          <input id="category-split-fixed" type="number" min="0" max={MAX_PERCENTAGE} name="poolSplitFixedPct"
            value={formValues.poolSplitFixedPct} onChange={handleInputChange} className={getInputClass(formErrors.poolSplitFixedPct)} />
        </FormField>
        <FormField label="Sharing %" htmlFor="category-split-sharing" required error={formErrors.poolSplitSharingPct}>
          <input id="category-split-sharing" type="number" min="0" max={MAX_PERCENTAGE} name="poolSplitSharingPct"
            value={formValues.poolSplitSharingPct} onChange={handleInputChange} className={getInputClass(formErrors.poolSplitSharingPct)} />
        </FormField>
        <FormField label="Rental %" htmlFor="category-split-rental" required error={formErrors.poolSplitRentalPct}>
          <input id="category-split-rental" type="number" min="0" max={MAX_PERCENTAGE} name="poolSplitRentalPct"
            value={formValues.poolSplitRentalPct} onChange={handleInputChange} className={getInputClass(formErrors.poolSplitRentalPct)} />
        </FormField>
      </div>
      {formErrors.poolSplitTotal && <div className="field-error">{formErrors.poolSplitTotal}</div>}

      {isEditMode && (
        <FormField label="Status" htmlFor="category-status">
          <select id="category-status" name="status" value={formValues.status} onChange={handleInputChange}>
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
          {isEditMode ? 'Save Changes' : 'Save Category'}
        </button>
      </div>
    </form>
  );
}

export default CategoryForm;
