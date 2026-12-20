import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import Modal from '../../components/common/Modal';
import FormField from '../../components/common/FormField';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import CategoryForm from './CategoryForm';
import ModelForm from './ModelForm';
import PoolTypePicker from './PoolTypePicker';
import UnitSerialTable from './UnitSerialTable';
import PasteSerialsForm from './PasteSerialsForm';
import * as assetService from '../../services/assetService';
import * as categoryService from '../../services/categoryService';
import * as modelService from '../../services/modelService';
import { useHospitals } from '../../hooks/useHospitals';
import { useToast } from '../../hooks/useToast';
import {
  CENTRAL_WAREHOUSE_NAME,
  INITIAL_CALIBRATION_OPTIONS,
  INITIAL_INSPECTION_OPTIONS,
  MAX_BATCH_SIZE,
  MIN_BATCH_SIZE,
  MIN_INTERVAL_DAYS,
  POOL_TYPES,
} from '../../constants/inventory';
import { INVENTORY_PATHS } from '../../constants/menus';
import { LOCATION_LABEL_MAX_LENGTH } from '../../constants/validationRules';
import { getTodayIsoDate } from '../../utils/format';
import { findById, getActiveItems } from '../../utils/lookups';
import { hasNoErrors, getInputClass } from '../../utils/validators';
import {
  applyModelDefaults,
  buildInitialFormValues,
  buildRegistrationRequest,
  buildUnitsFromSerials,
  fillEmptySerials,
  resizeUnitList,
  toValidQuantity,
  validateRegistration,
  buildEmptyUnit,
} from './addEquipmentHelpers';
import './AddEquipmentPage.css';

// Which small modal is open (null = none).
const MODALS = {
  NEW_CATEGORY: 'newCategory',
  NEW_MODEL: 'newModel',
  PASTE_SERIALS: 'pasteSerials',
};

// Active models grouped under their active category, for the <optgroup> model picker.
function groupModelsByCategory(categoryList, modelList) {
  const activeModels = getActiveItems(modelList);
  const groups = [];
  for (const category of getActiveItems(categoryList)) {
    const modelsOfCategory = activeModels.filter((model) => model.categoryId === category.categoryId);
    if (modelsOfCategory.length > 0) {
      groups.push({ category, models: modelsOfCategory });
    }
  }
  return groups;
}

/**
 * Add / Bulk Registration ("/inventory/equipment/new"), ported from EquipCare_Updated/inventory-manager/add-equipment.*
 * Registers 1 to 100 units of one model in one go. The server creates the asset IDs, history and expenses.
 */
function AddEquipmentPage() {
  const navigate = useNavigate();
  const { showToast } = useToast();
  const { hospitalList } = useHospitals();

  const [categoryList, setCategoryList] = useState([]);
  const [modelList, setModelList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  const [formValues, setFormValues] = useState(buildInitialFormValues());
  const [unitList, setUnitList] = useState([buildEmptyUnit()]);
  const [formErrors, setFormErrors] = useState({});
  const [saveError, setSaveError] = useState('');
  const [isSaving, setIsSaving] = useState(false);
  const [openModal, setOpenModal] = useState(null);

  useEffect(() => {
    loadCatalog();
  }, []);

  async function loadCatalog() {
    try {
      setIsLoading(true);
      setLoadError('');
      const [categories, models] = await Promise.all([categoryService.getCategories(), modelService.getModels()]);
      setCategoryList(categories);
      setModelList(models);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  // ---------- Input handlers ----------

  function handleInputChange(event) {
    const { name, value } = event.target;
    setFormValues({ ...formValues, [name]: value });
    setFormErrors({ ...formErrors, [name]: '' });
  }

  function handleCheckboxChange(event) {
    const { name, checked } = event.target;
    setFormValues({ ...formValues, [name]: checked });
  }

  function selectModel(model) {
    setFormValues(applyModelDefaults(formValues, model, categoryList));
    setFormErrors({ ...formErrors, modelId: '' });
  }

  function handleModelChange(event) {
    const model = findById(modelList, 'modelId', event.target.value);
    if (model) {
      selectModel(model);
    } else {
      setFormValues({ ...formValues, modelId: '' });
    }
  }

  // Changing the quantity adds or removes rows in the serial number table.
  function handleQuantityChange(event) {
    const quantityText = event.target.value;
    setFormValues({ ...formValues, quantity: quantityText });
    setFormErrors({ ...formErrors, quantity: '' });
    const validQuantity = toValidQuantity(quantityText);
    if (validQuantity !== null) {
      setUnitList(resizeUnitList(unitList, validQuantity));
    }
  }

  function handlePoolTypeChange(poolType) {
    setFormValues({ ...formValues, poolType });
    setFormErrors({ ...formErrors, hospitalId: '' });
  }

  function handleUnitChange(rowIndex, fieldName, value) {
    const newUnitList = [...unitList];
    newUnitList[rowIndex] = { ...newUnitList[rowIndex], [fieldName]: value };
    setUnitList(newUnitList);
    setFormErrors({ ...formErrors, serialNumbers: '' });
  }

  function handleAutoGenerateSerials() {
    setUnitList(fillEmptySerials(unitList, formValues.serialPrefix));
    setFormErrors({ ...formErrors, serialNumbers: '' });
  }

  function handleSerialsPasted(serialList) {
    setUnitList(buildUnitsFromSerials(serialList, unitList));
    setFormValues({ ...formValues, quantity: String(serialList.length) });
    setFormErrors({ ...formErrors, quantity: '', serialNumbers: '' });
    setOpenModal(null);
    showToast(serialList.length + ' serial number(s) applied.');
  }

  // ---------- Inline "+ New Category" / "+ New Model" ----------

  function handleCategoryCreated(savedCategory) {
    setOpenModal(null);
    showToast('Category ' + savedCategory.categoryId + ' created.');
    loadCatalog();
  }

  function handleModelCreated(savedModel) {
    setOpenModal(null);
    showToast('Model ' + savedModel.modelId + ' created.');
    setModelList([...modelList, savedModel]);
    selectModel(savedModel);
  }

  // ---------- Save ----------

  async function handleSubmit(event) {
    event.preventDefault();
    setSaveError('');

    const errors = validateRegistration(formValues, unitList);
    setFormErrors(errors);
    if (!hasNoErrors(errors)) {
      setSaveError('Please fix the highlighted fields.');
      return;
    }

    try {
      setIsSaving(true);
      const createdAssets = await assetService.registerBatch(buildRegistrationRequest(formValues, unitList));
      const firstAssetId = createdAssets[0].assetId;
      const lastAssetId = createdAssets[createdAssets.length - 1].assetId;
      showToast('Registered ' + createdAssets.length + ' asset(s): ' + firstAssetId + ' .. ' + lastAssetId);
      navigate(INVENTORY_PATHS.EQUIPMENT);
    } catch (error) {
      setSaveError(error.message);
      setFormErrors(error.fieldErrors);
      setIsSaving(false);
    }
  }

  // ---------- Sections ----------

  const selectedModel = findById(modelList, 'modelId', formValues.modelId);

  function renderEquipmentSection() {
    const modelGroups = groupModelsByCategory(categoryList, modelList);

    return (
      <div className="add-equipment-section">
        <div className="add-equipment-section-head">
          <div>
            <span className="add-equipment-step">A</span>
            <strong>Equipment Information</strong>
          </div>
          <div className="add-equipment-head-actions">
            <button type="button" className="btn btn-secondary btn-xs" onClick={() => setOpenModal(MODALS.NEW_CATEGORY)}>
              + New Category
            </button>
            <button type="button" className="btn btn-secondary btn-xs" onClick={() => setOpenModal(MODALS.NEW_MODEL)}>
              + New Model
            </button>
          </div>
        </div>
        <div className="add-equipment-section-body">
          <div className="grid-form-2">
            <FormField label="Equipment Model" htmlFor="add-equipment-model" required error={formErrors.modelId}>
              <select id="add-equipment-model" value={formValues.modelId} onChange={handleModelChange}
                className={getInputClass(formErrors.modelId)}>
                <option value="">Select Model...</option>
                {modelGroups.map((group) => (
                  <optgroup key={group.category.categoryId} label={group.category.categoryName + ' (' + group.category.categoryCode + ')'}>
                    {group.models.map((model) => (
                      <option key={model.modelId} value={model.modelId}>{model.equipmentName + ' — ' + model.modelNumber}</option>
                    ))}
                  </optgroup>
                ))}
              </select>
            </FormField>
            <FormField label={'Quantity (' + MIN_BATCH_SIZE + '–' + MAX_BATCH_SIZE + ')'} htmlFor="add-equipment-quantity" required
              error={formErrors.quantity}>
              <input id="add-equipment-quantity" type="number" min={MIN_BATCH_SIZE} max={MAX_BATCH_SIZE} value={formValues.quantity}
                onChange={handleQuantityChange} className={getInputClass(formErrors.quantity)} />
            </FormField>
          </div>

          <div className="grid-form-4">
            <FormField label="Category" htmlFor="add-equipment-category-name">
              <input id="add-equipment-category-name" type="text" readOnly value={selectedModel ? selectedModel.categoryName : ''} />
            </FormField>
            <FormField label="Equipment Name" htmlFor="add-equipment-name">
              <input id="add-equipment-name" type="text" readOnly value={selectedModel ? selectedModel.equipmentName : ''} />
            </FormField>
            <FormField label="Manufacturer" htmlFor="add-equipment-manufacturer">
              <input id="add-equipment-manufacturer" type="text" readOnly value={selectedModel ? selectedModel.manufacturer : ''} />
            </FormField>
            <FormField label="Model Number" htmlFor="add-equipment-model-number">
              <input id="add-equipment-model-number" type="text" readOnly value={selectedModel ? selectedModel.modelNumber : ''} />
            </FormField>
          </div>

          <div className="grid-form-4">
            <FormField label="Purchase Date" htmlFor="add-equipment-purchase-date" error={formErrors.purchaseDate}>
              <input id="add-equipment-purchase-date" type="date" name="purchaseDate" max={getTodayIsoDate()} value={formValues.purchaseDate}
                onChange={handleInputChange} className={getInputClass(formErrors.purchaseDate)} />
            </FormField>
            <FormField label="Purchase Cost / Unit (INR)" htmlFor="add-equipment-cost" error={formErrors.purchaseCost}>
              <input id="add-equipment-cost" type="number" min="0" name="purchaseCost" value={formValues.purchaseCost}
                onChange={handleInputChange} className={getInputClass(formErrors.purchaseCost)} />
            </FormField>
            <FormField label="Supplier" htmlFor="add-equipment-supplier" error={formErrors.supplierName}>
              <input id="add-equipment-supplier" type="text" name="supplierName" value={formValues.supplierName}
                onChange={handleInputChange} className={getInputClass(formErrors.supplierName)} />
            </FormField>
            <FormField label="Warranty Expiry" htmlFor="add-equipment-warranty" hint="(empty = 3 years)" error={formErrors.warrantyExpiryDate}>
              <input id="add-equipment-warranty" type="date" name="warrantyExpiryDate" min={formValues.purchaseDate} value={formValues.warrantyExpiryDate}
                onChange={handleInputChange} className={getInputClass(formErrors.warrantyExpiryDate)} />
            </FormField>
          </div>

          <FormField label="Invoice / PO Doc" htmlFor="add-equipment-invoice" error={formErrors.invoiceReference}>
            <input id="add-equipment-invoice" type="text" name="invoiceReference" value={formValues.invoiceReference}
              placeholder="e.g. PO-2026-0042" onChange={handleInputChange} className={getInputClass(formErrors.invoiceReference)} />
          </FormField>
        </div>
      </div>
    );
  }

  function renderSerialSection() {
    return (
      <div className="add-equipment-section">
        <div className="add-equipment-section-head">
          <div>
            <span className="add-equipment-step">B</span>
            <strong>Individual Asset Generation &amp; Serial Numbers</strong>
          </div>
          <div className="add-equipment-head-actions">
            <input type="text" name="serialPrefix" aria-label="Serial number prefix" value={formValues.serialPrefix}
              onChange={handleInputChange} className="add-equipment-prefix-input" />
            <button type="button" className="btn btn-secondary btn-xs" onClick={handleAutoGenerateSerials}>
              Auto-Generate Serials
            </button>
            <button type="button" className="btn btn-secondary btn-xs" onClick={() => setOpenModal(MODALS.PASTE_SERIALS)}>
              Paste Serial List
            </button>
          </div>
        </div>
        <div className="add-equipment-section-body">
          <p className="small-text muted-text">
            Permanent asset IDs (for example <span className="mono">EQ-VNT-000011</span>) are created by the server when you save.
            Auto-generate fills only the empty boxes, using the prefix on the right.
          </p>
          {formErrors.serialNumbers && <div className="field-error">{formErrors.serialNumbers}</div>}
          <UnitSerialTable unitList={unitList} highlightEmpty={Boolean(formErrors.serialNumbers)} onUnitChange={handleUnitChange} />
        </div>
      </div>
    );
  }

  function renderPoolAndLocationSections() {
    const isFixedReserve = formValues.poolType === POOL_TYPES.FIXED_RESERVE;
    return (
      <div className="grid-2">
        <div className="add-equipment-section">
          <div className="add-equipment-section-head">
            <div>
              <span className="add-equipment-step">C</span>
              <strong>Equipment Pool Classification</strong>
            </div>
          </div>
          <div className="add-equipment-section-body">
            <PoolTypePicker selectedPoolType={formValues.poolType} onChange={handlePoolTypeChange} />
          </div>
        </div>

        <div className="add-equipment-section">
          <div className="add-equipment-section-head">
            <div>
              <span className="add-equipment-step">D</span>
              <strong>Initial Location &amp; Custody</strong>
            </div>
          </div>
          <div className="add-equipment-section-body">
            <FormField label="Assign Initial Location" htmlFor="add-equipment-hospital" required={isFixedReserve}
              hint={isFixedReserve ? '(Fixed Reserve needs a hospital)' : ''} error={formErrors.hospitalId}>
              <select id="add-equipment-hospital" name="hospitalId" value={formValues.hospitalId} onChange={handleInputChange}
                className={getInputClass(formErrors.hospitalId)}>
                <option value="">{CENTRAL_WAREHOUSE_NAME}</option>
                {getActiveItems(hospitalList).map((hospital) => (
                  <option key={hospital.hospitalId} value={hospital.hospitalId}>
                    {hospital.hospitalName + ' (' + hospital.hospitalCode + ')'}
                  </option>
                ))}
              </select>
            </FormField>
            <FormField label="Physical Bay / Room Label" htmlFor="add-equipment-location" required error={formErrors.locationLabel}>
              <input id="add-equipment-location" type="text" name="locationLabel" value={formValues.locationLabel} maxLength={LOCATION_LABEL_MAX_LENGTH}
                onChange={handleInputChange} className={getInputClass(formErrors.locationLabel)} />
            </FormField>
          </div>
        </div>
      </div>
    );
  }

  function renderReadinessSection() {
    return (
      <div className="add-equipment-section">
        <div className="add-equipment-section-head">
          <div>
            <span className="add-equipment-step">E</span>
            <strong>Maintenance, Calibration &amp; Safety Configuration</strong>
          </div>
        </div>
        <div className="add-equipment-section-body">
          <div className="grid-form-3">
            <label className="checkbox-row">
              <input type="checkbox" name="maintenanceRequired" checked={formValues.maintenanceRequired} onChange={handleCheckboxChange} />
              Maintenance required
            </label>
            <label className="checkbox-row">
              <input type="checkbox" name="calibrationRequired" checked={formValues.calibrationRequired} onChange={handleCheckboxChange} />
              Calibration required
            </label>
            <label className="checkbox-row">
              <input type="checkbox" name="inspectionRequired" checked={formValues.inspectionRequired} onChange={handleCheckboxChange} />
              Initial safety inspection required (recommended)
            </label>
          </div>

          <div className="grid-form-4">
            <FormField label="Maintenance Interval (Days)" htmlFor="add-equipment-maint-days" hint="(empty = model default)"
              error={formErrors.maintenanceIntervalDays}>
              <input id="add-equipment-maint-days" type="number" min={MIN_INTERVAL_DAYS} name="maintenanceIntervalDays"
                value={formValues.maintenanceIntervalDays} disabled={!formValues.maintenanceRequired}
                onChange={handleInputChange} className={getInputClass(formErrors.maintenanceIntervalDays)} />
            </FormField>
            <FormField label="Calibration Interval (Days)" htmlFor="add-equipment-cal-days" hint="(empty = model default)"
              error={formErrors.calibrationIntervalDays}>
              <input id="add-equipment-cal-days" type="number" min={MIN_INTERVAL_DAYS} name="calibrationIntervalDays"
                value={formValues.calibrationIntervalDays} disabled={!formValues.calibrationRequired}
                onChange={handleInputChange} className={getInputClass(formErrors.calibrationIntervalDays)} />
            </FormField>
            <FormField label="Initial Inspection Status" htmlFor="add-equipment-initial-inspection" error={formErrors.initialInspectionStatus}>
              <select id="add-equipment-initial-inspection" name="initialInspectionStatus" value={formValues.initialInspectionStatus}
                disabled={!formValues.inspectionRequired} onChange={handleInputChange}>
                {INITIAL_INSPECTION_OPTIONS.map((option) => (
                  <option key={option.value} value={option.value}>{option.label}</option>
                ))}
              </select>
            </FormField>
            <FormField label="Initial Calibration Status" htmlFor="add-equipment-initial-calibration" error={formErrors.initialCalibrationStatus}>
              <select id="add-equipment-initial-calibration" name="initialCalibrationStatus" value={formValues.initialCalibrationStatus}
                disabled={!formValues.calibrationRequired} onChange={handleInputChange}>
                {INITIAL_CALIBRATION_OPTIONS.map((option) => (
                  <option key={option.value} value={option.value}>{option.label}</option>
                ))}
              </select>
            </FormField>
          </div>
        </div>
      </div>
    );
  }

  if (isLoading) {
    return <Loader text="Loading categories and models..." />;
  }

  if (loadError) {
    return <ErrorMessage message={loadError} onRetry={loadCatalog} />;
  }

  return (
    <>
      <form className="add-equipment-form" noValidate onSubmit={handleSubmit}>
        <div className="callout callout-info">
          <span>
            <strong>Unified Single &amp; Bulk Registration:</strong> Enter Quantity = 1 or Quantity &gt; 1 to create permanent Asset IDs
            (<span className="mono">EQ-XXX-000001</span>), serial records, maintenance schedules, and inspection tasks in one atomic operation.
          </span>
        </div>

        {renderEquipmentSection()}
        {renderSerialSection()}
        {renderPoolAndLocationSections()}
        {renderReadinessSection()}

        <ErrorMessage message={saveError} />

        <div className="add-equipment-footer">
          <Link className="btn btn-secondary" to={INVENTORY_PATHS.EQUIPMENT}>Cancel</Link>
          <button type="submit" className="btn btn-primary" disabled={isSaving}>
            {isSaving ? 'Registering...' : 'Register Equipment & Generate Assets'}
          </button>
        </div>
      </form>

      <Modal title="Create Equipment Category" isOpen={openModal === MODALS.NEW_CATEGORY} onClose={() => setOpenModal(null)}>
        <CategoryForm category={null} onSaved={handleCategoryCreated} onCancel={() => setOpenModal(null)} />
      </Modal>

      <Modal title="Create Equipment Model" isOpen={openModal === MODALS.NEW_MODEL} onClose={() => setOpenModal(null)}>
        <ModelForm model={null} categoryList={categoryList} onSaved={handleModelCreated} onCancel={() => setOpenModal(null)} />
      </Modal>

      <Modal title="Paste Serial Numbers" isOpen={openModal === MODALS.PASTE_SERIALS} onClose={() => setOpenModal(null)}>
        <PasteSerialsForm onApply={handleSerialsPasted} onCancel={() => setOpenModal(null)} />
      </Modal>
    </>
  );
}

export default AddEquipmentPage;
