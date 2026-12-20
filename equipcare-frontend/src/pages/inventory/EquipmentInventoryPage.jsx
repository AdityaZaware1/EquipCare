import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import DataTable from '../../components/common/DataTable';
import FilterBar from '../../components/common/FilterBar';
import StatCard from '../../components/common/StatCard';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import AssetDetailsDrawer from '../../components/domain/AssetDetailsDrawer';
import * as assetService from '../../services/assetService';
import * as categoryService from '../../services/categoryService';
import * as inventoryDashboardService from '../../services/inventoryDashboardService';
import { useHospitals } from '../../hooks/useHospitals';
import {
  CENTRAL_HOSPITAL_FILTER,
  CENTRAL_WAREHOUSE_NAME,
  CONDITION_OPTIONS,
  EQUIPMENT_FILTER_PARAMS,
  OPERATIONAL_STATUSES,
  OPERATIONAL_STATUS_OPTIONS,
  POOL_TYPE_OPTIONS,
} from '../../constants/inventory';
import { INVENTORY_PATHS } from '../../constants/menus';
import { getStatusLabel } from '../../constants/statuses';
import { ASSET_TABLE_PAGE_SIZE, SEARCH_DELAY_MS } from '../../constants/uiSettings';
import { getLocationCode } from '../../utils/lookups';
import './EquipmentInventoryPage.css';

// Reads every filter from the URL, for example ?pool=FIXED_RESERVE -> { pool: 'FIXED_RESERVE', ... }.
function readFiltersFromUrl(searchParams) {
  const filterValues = {};
  for (const paramName of Object.values(EQUIPMENT_FILTER_PARAMS)) {
    filterValues[paramName] = searchParams.get(paramName) || '';
  }
  return filterValues;
}

// Turns the URL filter names into the query names the API expects (GET /api/inventory/assets).
function buildAssetFilters(filterValues) {
  return {
    search: filterValues[EQUIPMENT_FILTER_PARAMS.SEARCH],
    categoryId: filterValues[EQUIPMENT_FILTER_PARAMS.CATEGORY],
    hospitalId: filterValues[EQUIPMENT_FILTER_PARAMS.HOSPITAL],
    poolType: filterValues[EQUIPMENT_FILTER_PARAMS.POOL],
    operationalStatus: filterValues[EQUIPMENT_FILTER_PARAMS.STATUS],
    condition: filterValues[EQUIPMENT_FILTER_PARAMS.CONDITION],
  };
}

// A copy of the URL query values with one filter set (or removed, when the value is empty).
function buildParamsWithFilter(currentParams, paramName, value) {
  const newParams = new URLSearchParams(currentParams);
  if (value) {
    newParams.set(paramName, value);
  } else {
    newParams.delete(paramName);
  }
  return newParams;
}

// [ 'AVAILABLE', ... ] -> [ { value: 'AVAILABLE', label: 'Available' }, ... ] for a dropdown.
function toLabelledOptions(values) {
  return values.map((value) => ({ value, label: getStatusLabel(value) }));
}

// Number of assets with one operational status in the dashboard summary.
function getStatusCount(summary, status) {
  if (!summary) {
    return '—';
  }
  return summary.byOperationalStatus[status] || 0;
}

/**
 * Equipment Inventory ("/inventory/equipment"), ported from EquipCare_Updated/inventory-manager/equipment-inventory.*
 * The central registry of every physical unit, with filters and the asset details drawer.
 *
 * The filters live in the URL (for example ?pool=FIXED_RESERVE&status=AVAILABLE),
 * so dashboard cards can link straight to a filtered list. The server does the filtering.
 */
function EquipmentInventoryPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const { hospitalList } = useHospitals();

  const [assetList, setAssetList] = useState([]);
  const [isLoadingAssets, setIsLoadingAssets] = useState(true);
  const [assetsError, setAssetsError] = useState('');

  const [categoryList, setCategoryList] = useState([]);
  const [summary, setSummary] = useState(null);
  const [pageError, setPageError] = useState('');

  // The search box has its own state, so we only ask the server after the user stops typing.
  const [searchText, setSearchText] = useState(searchParams.get(EQUIPMENT_FILTER_PARAMS.SEARCH) || '');
  const [selectedAssetId, setSelectedAssetId] = useState(null);

  const filterValues = readFiltersFromUrl(searchParams);

  useEffect(() => {
    loadCategoriesAndSummary();
  }, []);

  // Reload the list every time the filters in the URL change.
  useEffect(() => {
    loadAssets(buildAssetFilters(readFiltersFromUrl(searchParams)));
  }, [searchParams]);

  // Copy the search text into the URL a short moment after the last key press.
  useEffect(() => {
    const searchInUrl = searchParams.get(EQUIPMENT_FILTER_PARAMS.SEARCH) || '';
    if (searchText === searchInUrl) {
      return undefined;
    }
    const timerId = setTimeout(() => {
      setSearchParams(buildParamsWithFilter(searchParams, EQUIPMENT_FILTER_PARAMS.SEARCH, searchText), { replace: true });
    }, SEARCH_DELAY_MS);
    return () => clearTimeout(timerId);
  }, [searchText, searchParams, setSearchParams]);

  async function loadCategoriesAndSummary() {
    try {
      setPageError('');
      const [categories, inventorySummary] = await Promise.all([
        categoryService.getCategories(),
        inventoryDashboardService.getInventorySummary(),
      ]);
      setCategoryList(categories);
      setSummary(inventorySummary);
    } catch (error) {
      setPageError(error.message);
    }
  }

  async function loadAssets(assetFilters) {
    try {
      setIsLoadingAssets(true);
      setAssetsError('');
      const assets = await assetService.getAssets(assetFilters);
      setAssetList(assets);
    } catch (error) {
      setAssetsError(error.message);
    } finally {
      setIsLoadingAssets(false);
    }
  }

  // Sets (or removes, when empty) one filter in the URL and keeps the others.
  function updateFilter(paramName, value) {
    setSearchParams(buildParamsWithFilter(searchParams, paramName, value), { replace: true });
  }

  function reloadAssets() {
    loadAssets(buildAssetFilters(filterValues));
  }

  function handleFilterChange(fieldName, value) {
    if (fieldName === EQUIPMENT_FILTER_PARAMS.SEARCH) {
      setSearchText(value);
      return;
    }
    updateFilter(fieldName, value);
  }

  function resetFilters() {
    setSearchText('');
    setSearchParams({}, { replace: true });
  }

  // Called by the drawer after Edit / Reclassify / Retire.
  function handleAssetUpdated() {
    reloadAssets();
    loadCategoriesAndSummary();
  }

  const categoryOptions = categoryList.map((category) => ({ value: category.categoryId, label: category.categoryName }));

  const hospitalOptions = [{ value: CENTRAL_HOSPITAL_FILTER, label: CENTRAL_WAREHOUSE_NAME }];
  for (const hospital of hospitalList) {
    hospitalOptions.push({ value: hospital.hospitalId, label: hospital.hospitalName });
  }

  const filterFields = [
    { name: EQUIPMENT_FILTER_PARAMS.SEARCH, label: 'Asset ID / Name / Serial', type: 'search', placeholder: 'EQ-VNT-..., serial...' },
    { name: EQUIPMENT_FILTER_PARAMS.CATEGORY, label: 'Category', type: 'select', allLabel: 'All Categories', options: categoryOptions },
    { name: EQUIPMENT_FILTER_PARAMS.HOSPITAL, label: 'Current Location', type: 'select', allLabel: 'All Locations', options: hospitalOptions },
    { name: EQUIPMENT_FILTER_PARAMS.POOL, label: 'Pool Type', type: 'select', allLabel: 'All Pools', options: toLabelledOptions(POOL_TYPE_OPTIONS) },
    {
      name: EQUIPMENT_FILTER_PARAMS.STATUS,
      label: 'Operational Status',
      type: 'select',
      allLabel: 'All Statuses',
      options: toLabelledOptions(OPERATIONAL_STATUS_OPTIONS),
    },
    { name: EQUIPMENT_FILTER_PARAMS.CONDITION, label: 'Condition', type: 'select', allLabel: 'All', options: toLabelledOptions(CONDITION_OPTIONS) },
  ];

  const columns = [
    { key: 'assetId', label: 'Asset ID', render: (asset) => <strong className="mono">{asset.assetId}</strong> },
    { key: 'equipmentName', label: 'Equipment Name' },
    { key: 'categoryName', label: 'Category' },
    { key: 'modelNumber', label: 'Model' },
    { key: 'serialNumber', label: 'Serial Number', render: (asset) => <span className="mono">{asset.serialNumber}</span> },
    { key: 'currentHospitalId', label: 'Current Hospital', render: (asset) => getLocationCode(hospitalList, asset.currentHospitalId) },
    { key: 'poolType', label: 'Pool Type', render: (asset) => <StatusBadge status={asset.poolType} /> },
    { key: 'operationalStatus', label: 'Operational Status', render: (asset) => <StatusBadge status={asset.operationalStatus} /> },
    { key: 'maintenanceStatus', label: 'Maintenance', render: (asset) => <StatusBadge status={asset.maintenanceStatus} /> },
    { key: 'calibrationStatus', label: 'Calibration', render: (asset) => <StatusBadge status={asset.calibrationStatus} /> },
    { key: 'sanitizationStatus', label: 'Sanitization', render: (asset) => <StatusBadge status={asset.sanitizationStatus} /> },
    {
      key: 'actions',
      label: 'Actions',
      render: (asset) => (
        <div className="table-actions">
          <button type="button" className="btn btn-secondary btn-xs" onClick={() => setSelectedAssetId(asset.assetId)}>
            Details
          </button>
        </div>
      ),
    },
  ];

  let blockedCount = '—';
  let totalCount = '—';
  if (summary) {
    blockedCount = summary.maintenanceBlockedCount;
    totalCount = summary.totalAssets;
  }

  return (
    <>
      <ErrorMessage message={pageError} onRetry={loadCategoriesAndSummary} />

      <div className="kpi-grid">
        <StatCard label="Total Assets" value={totalCount} accent="navy" />
        <StatCard label="Available" value={getStatusCount(summary, OPERATIONAL_STATUSES.AVAILABLE)} accent="green" />
        <StatCard label="Reserved" value={getStatusCount(summary, OPERATIONAL_STATUSES.RESERVED)} accent="blue" />
        <StatCard label="In Use" value={getStatusCount(summary, OPERATIONAL_STATUSES.IN_USE)} accent="navy" />
        <StatCard label="In Transit" value={getStatusCount(summary, OPERATIONAL_STATUSES.IN_TRANSIT)} accent="teal" />
        <StatCard label="Maintenance / Blocked" value={blockedCount} accent="red" />
      </div>

      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Centralized Physical Equipment Registry</h2>
            <p className="card-subtitle">
              Showing {assetList.length} physical units (central organization ownership)
            </p>
          </div>
          <div className="equipment-inventory-actions">
            <button type="button" className="btn btn-secondary btn-sm" onClick={resetFilters}>
              Reset Filters
            </button>
            <Link className="btn btn-primary btn-sm" to={INVENTORY_PATHS.ADD_EQUIPMENT}>
              + Register Equipment
            </Link>
          </div>
        </div>

        <FilterBar fields={filterFields} values={{ ...filterValues, [EQUIPMENT_FILTER_PARAMS.SEARCH]: searchText }}
          onChange={handleFilterChange} />

        {isLoadingAssets && <Loader text="Loading equipment..." />}
        {assetsError && (
          <div className="card-body">
            <ErrorMessage message={assetsError} onRetry={reloadAssets} />
          </div>
        )}
        {!isLoadingAssets && !assetsError && (
          <DataTable columns={columns} rows={assetList} rowKey="assetId" pageSize={ASSET_TABLE_PAGE_SIZE}
            emptyText="No equipment units match your filters." />
        )}
      </div>

      <AssetDetailsDrawer
        assetId={selectedAssetId}
        hospitalList={hospitalList}
        canManage
        onClose={() => setSelectedAssetId(null)}
        onUpdated={handleAssetUpdated}
      />
    </>
  );
}

export default EquipmentInventoryPage;
