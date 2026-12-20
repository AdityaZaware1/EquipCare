import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import DataTable from '../../components/common/DataTable';
import Modal from '../../components/common/Modal';
import Tabs from '../../components/common/Tabs';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import ReserveComplianceBadge from '../../components/domain/ReserveComplianceBadge';
import CategoryForm from './CategoryForm';
import ModelForm from './ModelForm';
import ReserveForm from './ReserveForm';
import * as categoryService from '../../services/categoryService';
import * as modelService from '../../services/modelService';
import * as reserveService from '../../services/reserveService';
import { useHospitals } from '../../hooks/useHospitals';
import { useToast } from '../../hooks/useToast';
import { CATEGORY_PAGE_TABS, CATEGORY_PAGE_TAB_PARAM } from '../../constants/inventory';
import { getLocationName } from '../../utils/lookups';
import './CategoriesModelsPage.css';

// Which form is open in the modal (null = none).
const FORM_TYPES = {
  CATEGORY: 'category',
  MODEL: 'model',
  RESERVE: 'reserve',
};

// The tab from the URL (?tab=reserves), or the first tab when the URL has none / an unknown one.
function getTabFromUrl(searchParams) {
  const tabFromUrl = searchParams.get(CATEGORY_PAGE_TAB_PARAM);
  const knownTabs = Object.values(CATEGORY_PAGE_TABS);
  if (knownTabs.includes(tabFromUrl)) {
    return tabFromUrl;
  }
  return CATEGORY_PAGE_TABS.CATEGORIES;
}

// "Every 90d" when the check applies, otherwise the "not applicable" text.
function formatCategoryInterval(isApplicable, intervalDays, notApplicableText) {
  if (!isApplicable) {
    return notApplicableText;
  }
  return 'Every ' + intervalDays + 'd';
}

// "90d / 180d" or "90d / N/A".
function formatModelIntervals(model) {
  let calibrationText = 'N/A';
  if (model.defaultCalibrationIntervalDays) {
    calibrationText = model.defaultCalibrationIntervalDays + 'd';
  }
  return model.defaultMaintenanceIntervalDays + 'd / ' + calibrationText;
}

/**
 * Categories & Models ("/inventory/categories-models"), ported from EquipCare_Updated/inventory-manager/categories-models.*
 * Three tabs: Categories, Equipment Models and Hospital Reserves (with the live check from the server).
 * The inventory manager can add AND edit each of them (the prototype could only add).
 */
function CategoriesModelsPage() {
  const { showToast } = useToast();
  const { hospitalList } = useHospitals();
  const [searchParams, setSearchParams] = useSearchParams();

  const [categoryList, setCategoryList] = useState([]);
  const [modelList, setModelList] = useState([]);
  const [reserveList, setReserveList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  // Modal state: which form, and which record is being edited (null = creating a new one).
  const [openForm, setOpenForm] = useState(null);
  const [recordBeingEdited, setRecordBeingEdited] = useState(null);

  const activeTab = getTabFromUrl(searchParams);

  useEffect(() => {
    loadPageData();
  }, []);

  async function loadPageData() {
    try {
      setIsLoading(true);
      setLoadError('');
      const [categories, models, reserves] = await Promise.all([
        categoryService.getCategories(),
        modelService.getModels(),
        reserveService.getReserves(),
      ]);
      setCategoryList(categories);
      setModelList(models);
      setReserveList(reserves);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  // The tab is kept in the URL, so a link like ?tab=reserves opens the right tab.
  function changeTab(tabKey) {
    setSearchParams({ [CATEGORY_PAGE_TAB_PARAM]: tabKey });
  }

  function openFormFor(formType, record) {
    setRecordBeingEdited(record);
    setOpenForm(formType);
  }

  function closeForm() {
    setOpenForm(null);
    setRecordBeingEdited(null);
  }

  // After any save: toast, close the modal, show the tab of the saved record, reload everything
  // (counts such as modelCount and the reserve checks come from the server).
  function handleSaved(savedText, tabKey) {
    showToast(savedText);
    closeForm();
    changeTab(tabKey);
    loadPageData();
  }

  function handleCategorySaved(savedCategory) {
    handleSaved('Category ' + savedCategory.categoryId + ' saved.', CATEGORY_PAGE_TABS.CATEGORIES);
  }

  function handleModelSaved(savedModel) {
    handleSaved('Model ' + savedModel.modelId + ' saved.', CATEGORY_PAGE_TABS.MODELS);
  }

  function handleReserveSaved(savedReserve) {
    handleSaved('Reserve rule ' + savedReserve.reserveId + ' saved.', CATEGORY_PAGE_TABS.RESERVES);
  }

  function renderEditButton(formType, record) {
    return (
      <div className="table-actions">
        <button type="button" className="btn btn-secondary btn-xs" onClick={() => openFormFor(formType, record)}>
          Edit
        </button>
      </div>
    );
  }

  const categoryColumns = [
    { key: 'categoryCode', label: 'Code', render: (category) => <strong className="mono">{category.categoryCode}</strong> },
    {
      key: 'categoryName',
      label: 'Category Name',
      render: (category) => (
        <div>
          <strong>{category.categoryName}</strong>
          <div className="small-text muted-text">{category.description}</div>
        </div>
      ),
    },
    {
      key: 'maintenance',
      label: 'Maintenance',
      render: (category) => formatCategoryInterval(category.maintenanceApplicable, category.defaultMaintenanceIntervalDays, 'No'),
    },
    {
      key: 'calibration',
      label: 'Calibration',
      render: (category) =>
        formatCategoryInterval(category.calibrationApplicable, category.defaultCalibrationIntervalDays, 'Not Required'),
    },
    {
      key: 'poolSplit',
      label: 'Default Split (Fix / Share / Rent)',
      render: (category) =>
        category.poolSplitFixedPct + '% / ' + category.poolSplitSharingPct + '% / ' + category.poolSplitRentalPct + '%',
    },
    { key: 'counts', label: 'Models / Units', render: (category) => category.modelCount + ' / ' + category.assetCount },
    { key: 'status', label: 'Status', render: (category) => <StatusBadge status={category.status} /> },
    { key: 'actions', label: 'Actions', render: (category) => renderEditButton(FORM_TYPES.CATEGORY, category) },
  ];

  const modelColumns = [
    { key: 'modelId', label: 'Model ID', render: (model) => <span className="mono">{model.modelId}</span> },
    {
      key: 'equipmentName',
      label: 'Equipment Name',
      render: (model) => (
        <div>
          <strong>{model.equipmentName}</strong>
          <div className="small-text muted-text">{model.specifications}</div>
        </div>
      ),
    },
    { key: 'categoryName', label: 'Category' },
    { key: 'manufacturer', label: 'Manufacturer & Model #', render: (model) => model.manufacturer + ' • ' + model.modelNumber },
    { key: 'intervals', label: 'Intervals (Maint/Cal)', render: (model) => formatModelIntervals(model) },
    { key: 'assetCount', label: 'Units', render: (model) => <strong>{model.assetCount}</strong> },
    { key: 'status', label: 'Status', render: (model) => <StatusBadge status={model.status} /> },
    { key: 'actions', label: 'Actions', render: (model) => renderEditButton(FORM_TYPES.MODEL, model) },
  ];

  const reserveColumns = [
    { key: 'reserveId', label: 'Reserve ID', render: (reserve) => <span className="mono">{reserve.reserveId}</span> },
    { key: 'hospitalId', label: 'Hospital', render: (reserve) => getLocationName(hospitalList, reserve.hospitalId) },
    { key: 'categoryName', label: 'Category' },
    { key: 'modelScope', label: 'Model Scope', render: (reserve) => reserve.equipmentName || 'All Models' },
    { key: 'minimumQuantity', label: 'Min Qty', render: (reserve) => <strong>{reserve.minimumQuantity}</strong> },
    { key: 'reservePercentage', label: 'Reserve %', render: (reserve) => reserve.reservePercentage + '%' },
    { key: 'compliance', label: 'Compliance', render: (reserve) => <ReserveComplianceBadge reserve={reserve} /> },
    { key: 'criticality', label: 'Criticality', render: (reserve) => <StatusBadge status={reserve.criticality} /> },
    { key: 'status', label: 'Status', render: (reserve) => <StatusBadge status={reserve.status} /> },
    { key: 'actions', label: 'Actions', render: (reserve) => renderEditButton(FORM_TYPES.RESERVE, reserve) },
  ];

  const tabList = [
    { key: CATEGORY_PAGE_TABS.CATEGORIES, label: 'Categories (' + categoryList.length + ')' },
    { key: CATEGORY_PAGE_TABS.MODELS, label: 'Equipment Models (' + modelList.length + ')' },
    { key: CATEGORY_PAGE_TABS.RESERVES, label: 'Hospital Reserves (' + reserveList.length + ')' },
  ];

  function renderActiveTab() {
    if (activeTab === CATEGORY_PAGE_TABS.MODELS) {
      return <DataTable columns={modelColumns} rows={modelList} rowKey="modelId" emptyText="No equipment models yet." />;
    }
    if (activeTab === CATEGORY_PAGE_TABS.RESERVES) {
      return (
        <>
          <div className="categories-models-callout-wrap">
            <div className="callout callout-info">
              <span>
                <strong>Reserve Protection Rule:</strong> Both Minimum Quantity and Reserve Percentage are checked; the more
                restrictive threshold applies.
              </span>
            </div>
          </div>
          <DataTable columns={reserveColumns} rows={reserveList} rowKey="reserveId" emptyText="No reserve rules yet." />
        </>
      );
    }
    return <DataTable columns={categoryColumns} rows={categoryList} rowKey="categoryId" emptyText="No categories yet." />;
  }

  return (
    <div className="card">
      <div className="card-header">
        <div>
          <h2 className="card-title">Master Equipment Catalog &amp; Reserve Policies</h2>
          <p className="card-subtitle">Manage reusable categories, models, pool ratios, and hospital emergency reserve floors</p>
        </div>
        <div className="categories-models-actions">
          <button type="button" className="btn btn-secondary btn-sm" onClick={() => openFormFor(FORM_TYPES.CATEGORY, null)}>
            + Add Category
          </button>
          <button type="button" className="btn btn-secondary btn-sm" onClick={() => openFormFor(FORM_TYPES.MODEL, null)}>
            + Add Model
          </button>
          <button type="button" className="btn btn-primary btn-sm" onClick={() => openFormFor(FORM_TYPES.RESERVE, null)}>
            + Add Reserve Rule
          </button>
        </div>
      </div>

      <Tabs tabList={tabList} activeKey={activeTab} onChange={changeTab} />

      {isLoading && <Loader text="Loading catalog..." />}
      {loadError && (
        <div className="card-body">
          <ErrorMessage message={loadError} onRetry={loadPageData} />
        </div>
      )}
      {!isLoading && !loadError && renderActiveTab()}

      <Modal
        title={recordBeingEdited ? 'Edit Category ' + recordBeingEdited.categoryCode : 'Create Equipment Category'}
        isOpen={openForm === FORM_TYPES.CATEGORY}
        onClose={closeForm}
      >
        <CategoryForm category={recordBeingEdited} onSaved={handleCategorySaved} onCancel={closeForm} />
      </Modal>

      <Modal
        title={recordBeingEdited ? 'Edit Model ' + recordBeingEdited.modelId : 'Create Equipment Model'}
        isOpen={openForm === FORM_TYPES.MODEL}
        onClose={closeForm}
      >
        <ModelForm model={recordBeingEdited} categoryList={categoryList} onSaved={handleModelSaved} onCancel={closeForm} />
      </Modal>

      <Modal
        title={recordBeingEdited ? 'Edit Reserve Rule ' + recordBeingEdited.reserveId : 'Configure Hospital Reserve Rule'}
        isOpen={openForm === FORM_TYPES.RESERVE}
        onClose={closeForm}
      >
        <ReserveForm
          reserve={recordBeingEdited}
          hospitalList={hospitalList}
          categoryList={categoryList}
          modelList={modelList}
          onSaved={handleReserveSaved}
          onCancel={closeForm}
        />
      </Modal>
    </div>
  );
}

export default CategoriesModelsPage;
