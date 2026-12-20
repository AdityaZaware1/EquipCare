import { useEffect, useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import Loader from '../../components/common/Loader';
import * as modelService from '../../services/modelService';
import * as requestService from '../../services/requestService';
import {
  DEFAULT_REQUEST_QUANTITY,
  DEFAULT_REQUIRED_DAYS,
  MAX_REQUEST_QUANTITY,
  MIN_REQUEST_QUANTITY,
  REQUEST_PRIORITIES,
  REQUEST_PRIORITY_OPTIONS,
} from '../../constants/sharing';
import { getStatusLabel } from '../../constants/statuses';
import { addDaysToToday, getTodayIsoDate } from '../../utils/format';
import { textOrNull } from '../../utils/formValues';
import { getActiveItems } from '../../utils/lookups';
import { getInputClass, hasNoErrors, validateRequired, validateWholeNumber } from '../../utils/validators';
import { NOTES_MAX_LENGTH, REASON_MAX_LENGTH } from '../../constants/validationRules';

function buildEmptyForm() {
  return {
    modelId: '',
    quantity: String(DEFAULT_REQUEST_QUANTITY),
    priority: REQUEST_PRIORITIES.NORMAL,
    purpose: '',
    requiredBy: addDaysToToday(DEFAULT_REQUIRED_DAYS),
    specialSpecifications: '',
    notes: '',
  };
}

// Groups the models by category name, for the <optgroup> list:
// [ { categoryName: 'Critical Care Equipment', models: [...] }, ... ]
function groupModelsByCategory(modelList) {
  const groupList = [];
  for (const model of modelList) {
    let group = groupList.find((existingGroup) => existingGroup.categoryName === model.categoryName);
    if (!group) {
      group = { categoryName: model.categoryName, models: [] };
      groupList.push(group);
    }
    group.models.push(model);
  }
  return groupList;
}

function validateForm(formValues) {
  const errors = {};
  errors.modelId = validateRequired(formValues.modelId, 'Equipment model');
  errors.quantity = validateWholeNumber(formValues.quantity, 'Quantity', MIN_REQUEST_QUANTITY, MAX_REQUEST_QUANTITY);
  errors.purpose = validateRequired(formValues.purpose, 'Clinical purpose');
  if (formValues.requiredBy && formValues.requiredBy < getTodayIsoDate()) {
    errors.requiredBy = 'Required By date cannot be in the past.';
  }
  return errors;
}

/**
 * "Submit Equipment Request" form (inside a Modal on Internal Sharing Requests and the Hospital Dashboard).
 * Ported from EquipCare_Updated/hospital-manager/requests.js (+ specs and notes from the contract).
 * Calls POST /api/inventory/requests. The hospital comes from the login token on the server.
 *
 * Props:
 *   onSaved  -> called with the new RequestResponse
 *   onCancel -> called when the user clicks Cancel
 */
function NewRequestForm({ onSaved, onCancel }) {
  const [modelList, setModelList] = useState([]);
  const [isLoadingModels, setIsLoadingModels] = useState(true);
  const [modelsError, setModelsError] = useState('');

  const [formValues, setFormValues] = useState(buildEmptyForm());
  const [formErrors, setFormErrors] = useState({});
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  useEffect(() => {
    loadModels();
  }, []);

  async function loadModels() {
    try {
      setIsLoadingModels(true);
      setModelsError('');
      const models = await modelService.getModels();
      setModelList(getActiveItems(models));
    } catch (error) {
      setModelsError(error.message);
    } finally {
      setIsLoadingModels(false);
    }
  }

  function handleChange(event) {
    const { name, value } = event.target;
    setFormValues({ ...formValues, [name]: value });
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const errors = validateForm(formValues);
    setFormErrors(errors);
    if (!hasNoErrors(errors)) {
      return;
    }

    try {
      setIsSaving(true);
      const savedRequest = await requestService.createRequest({
        modelId: formValues.modelId,
        quantity: Number(formValues.quantity),
        priority: formValues.priority,
        purpose: formValues.purpose.trim(),
        requiredBy: textOrNull(formValues.requiredBy),
        specialSpecifications: textOrNull(formValues.specialSpecifications),
        notes: textOrNull(formValues.notes),
      });
      onSaved(savedRequest);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setFormErrors(saveError.fieldErrors);
      setIsSaving(false);
    }
  }

  if (isLoadingModels) {
    return <Loader text="Loading equipment models..." />;
  }

  if (modelsError) {
    return <ErrorMessage message={modelsError} onRetry={loadModels} />;
  }

  const modelGroups = groupModelsByCategory(modelList);

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <FormField label="Equipment Model" htmlFor="new-request-model" required error={formErrors.modelId}>
        <select id="new-request-model" name="modelId" value={formValues.modelId} onChange={handleChange}
          className={getInputClass(formErrors.modelId)}>
          <option value="">Select equipment model...</option>
          {modelGroups.map((group) => (
            <optgroup key={group.categoryName} label={group.categoryName}>
              {group.models.map((model) => (
                <option key={model.modelId} value={model.modelId}>
                  {model.equipmentName} ({model.modelNumber})
                </option>
              ))}
            </optgroup>
          ))}
        </select>
      </FormField>

      <div className="grid-form-3">
        <FormField label="Quantity" htmlFor="new-request-quantity" required hint={'(max ' + MAX_REQUEST_QUANTITY + ')'}
          error={formErrors.quantity}>
          <input id="new-request-quantity" name="quantity" type="number" min={MIN_REQUEST_QUANTITY} max={MAX_REQUEST_QUANTITY}
            value={formValues.quantity} onChange={handleChange} className={getInputClass(formErrors.quantity)} />
        </FormField>

        <FormField label="Priority" htmlFor="new-request-priority" required error={formErrors.priority}>
          <select id="new-request-priority" name="priority" value={formValues.priority} onChange={handleChange}>
            {REQUEST_PRIORITY_OPTIONS.map((priority) => (
              <option key={priority} value={priority}>{getStatusLabel(priority)}</option>
            ))}
          </select>
        </FormField>

        <FormField label="Required By" htmlFor="new-request-required-by" error={formErrors.requiredBy}>
          <input id="new-request-required-by" name="requiredBy" type="date" min={getTodayIsoDate()} value={formValues.requiredBy}
            onChange={handleChange} className={getInputClass(formErrors.requiredBy)} />
        </FormField>
      </div>

      <FormField label="Clinical Purpose" htmlFor="new-request-purpose" required error={formErrors.purpose}>
        <input id="new-request-purpose" name="purpose" type="text" value={formValues.purpose} maxLength={REASON_MAX_LENGTH}
          placeholder="e.g., ICU surge — additional ventilator support" onChange={handleChange}
          className={getInputClass(formErrors.purpose)} />
      </FormField>

      <FormField label="Special Specifications" htmlFor="new-request-specs" hint="(optional)" error={formErrors.specialSpecifications}>
        <input id="new-request-specs" name="specialSpecifications" type="text" value={formValues.specialSpecifications} maxLength={NOTES_MAX_LENGTH}
          placeholder="e.g., Paediatric mode required" onChange={handleChange} />
      </FormField>

      <FormField label="Notes" htmlFor="new-request-notes" hint="(optional)" error={formErrors.notes}>
        <textarea id="new-request-notes" maxLength={NOTES_MAX_LENGTH} name="notes" rows="2" value={formValues.notes} onChange={handleChange} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Cancel</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>Submit Request</button>
      </div>
    </form>
  );
}

export default NewRequestForm;
