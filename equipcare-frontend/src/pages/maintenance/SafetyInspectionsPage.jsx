import { useEffect, useState } from 'react';
import DataTable from '../../components/common/DataTable';
import FilterBar from '../../components/common/FilterBar';
import StatCard from '../../components/common/StatCard';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import RecordOutcomeModal from '../../components/domain/RecordOutcomeModal';
import { showOutcomeToast } from '../../components/domain/outcomeMessages';
import * as maintenanceService from '../../services/maintenanceService';
import * as readinessService from '../../services/readinessService';
import { useHospitals } from '../../hooks/useHospitals';
import { useToast } from '../../hooks/useToast';
import { INSPECTION_STATUSES } from '../../constants/inventory';
import {
  BIOMED_LOCKED_STATUSES,
  INSPECTION_PAGE_ALL_LABEL,
  INSPECTION_PAGE_FILTERS,
  INSPECTION_PAGE_FILTER_OPTIONS,
  READINESS_FILTERS,
  RECORD_TYPES,
} from '../../constants/maintenance';
import { getStatusLabel } from '../../constants/statuses';
import { formatDate, formatDateTime, formatText } from '../../utils/format';
import { getLocationCode } from '../../utils/lookups';
import { assetMatchesSearch } from '../../utils/assetSearch';

const INSPECTION_ONLY = [RECORD_TYPES.INSPECTION];

const FILTER_FIELDS = [
  { name: 'search', label: 'Search', type: 'search', placeholder: 'Search Asset ID, Equipment, or Hospital...' },
  { name: 'inspection', label: 'Inspection', type: 'select', allLabel: INSPECTION_PAGE_ALL_LABEL, options: INSPECTION_PAGE_FILTER_OPTIONS },
];

function countByInspectionStatus(assetList, status) {
  return assetList.filter((asset) => asset.inspectionStatus === status).length;
}

function isPassed(asset) {
  return asset.inspectionStatus === INSPECTION_STATUSES.PASSED;
}

/**
 * Safety Inspections ("/maintenance/inspections"), ported from EquipCare_Updated/maintenance-team/inspections.*
 * Inspection KPIs, the table of assets that need inspections, a Conduct Inspection window and the inspection history.
 */
function SafetyInspectionsPage() {
  const { showToast } = useToast();
  const { hospitalList } = useHospitals();

  const [assetList, setAssetList] = useState([]);
  const [recordList, setRecordList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [filterValues, setFilterValues] = useState({ search: '', inspection: INSPECTION_PAGE_FILTERS.ALL });
  const [assetToInspect, setAssetToInspect] = useState(null);

  useEffect(() => {
    loadInspectionData();
  }, []);

  async function loadInspectionData() {
    try {
      setIsLoading(true);
      setLoadError('');
      const [allAssets, records] = await Promise.all([
        readinessService.getReadinessAssets(READINESS_FILTERS.ALL),
        maintenanceService.getInspectionRecords(),
      ]);
      setAssetList(allAssets.filter((asset) => asset.inspectionRequired));
      setRecordList(records);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function matchesInspectionFilter(asset) {
    if (filterValues.inspection === INSPECTION_PAGE_FILTERS.NEED_ACTION) {
      return !isPassed(asset);
    }
    if (filterValues.inspection === INSPECTION_PAGE_FILTERS.PASSED) {
      return isPassed(asset);
    }
    return true;
  }

  function handleFilterChange(fieldName, newValue) {
    setFilterValues({ ...filterValues, [fieldName]: newValue });
  }

  function handleInspectionSaved(savedRecord, recordType) {
    setAssetToInspect(null);
    showOutcomeToast(showToast, savedRecord, recordType);
    loadInspectionData();
  }

  function renderAction(asset) {
    if (BIOMED_LOCKED_STATUSES.includes(asset.operationalStatus)) {
      return <span className="small-text muted-text">Locked ({getStatusLabel(asset.operationalStatus)})</span>;
    }
    if (isPassed(asset)) {
      return (
        <button type="button" className="btn btn-secondary btn-xs" onClick={() => setAssetToInspect(asset)}>Re-Inspect</button>
      );
    }
    return (
      <button type="button" className="btn btn-primary btn-xs" onClick={() => setAssetToInspect(asset)}>Conduct Inspection</button>
    );
  }

  if (isLoading) {
    return <Loader text="Loading safety inspections..." />;
  }

  if (loadError) {
    return <ErrorMessage message={loadError} onRetry={loadInspectionData} />;
  }

  const filteredAssets = assetList.filter(
    (asset) => assetMatchesSearch(asset, filterValues.search, hospitalList) && matchesInspectionFilter(asset)
  );

  const assetColumns = [
    { key: 'assetId', label: 'Asset ID', render: (asset) => <strong className="mono">{asset.assetId}</strong> },
    { key: 'equipmentName', label: 'Equipment' },
    { key: 'hospital', label: 'Hospital', render: (asset) => getLocationCode(hospitalList, asset.currentHospitalId) },
    { key: 'operationalStatus', label: 'Operational Status', render: (asset) => <StatusBadge status={asset.operationalStatus} /> },
    { key: 'sanitizationStatus', label: 'Sanitization', render: (asset) => <StatusBadge status={asset.sanitizationStatus} /> },
    { key: 'lastInspectionDate', label: 'Last Inspection', render: (asset) => formatDate(asset.lastInspectionDate) },
    { key: 'inspectionStatus', label: 'Inspection Status', render: (asset) => <StatusBadge status={asset.inspectionStatus} /> },
    { key: 'actions', label: 'Action', render: renderAction },
  ];

  const recordColumns = [
    { key: 'inspectionId', label: 'Record ID', render: (record) => <strong className="mono">{record.inspectionId}</strong> },
    { key: 'assetId', label: 'Asset ID', render: (record) => <span className="mono">{record.assetId}</span> },
    { key: 'equipmentName', label: 'Equipment', render: (record) => formatText(record.equipmentName) },
    { key: 'result', label: 'Result', render: (record) => <StatusBadge status={record.result} /> },
    { key: 'checklistScore', label: 'Checklist Score', render: (record) => record.checklistScore + '%' },
    { key: 'notes', label: 'Findings', render: (record) => <span className="small-text">{formatText(record.notes)}</span> },
    { key: 'inspectorId', label: 'Inspector', render: (record) => formatText(record.inspectorId) },
    { key: 'performedAt', label: 'Performed', render: (record) => <span className="small-text">{formatDateTime(record.performedAt)}</span> },
  ];

  return (
    <>
      <div className="callout callout-info">
        <span>
          <strong>Safety Inspection Workflow:</strong> Only units failing safety checklist checks are quarantined. Pending or
          failed units require checklist completion before entering active sharing or hospital reserve pools.
        </span>
      </div>

      <div className="kpi-grid">
        <StatCard label="Inspection Tracked" value={assetList.length} accent="navy" />
        <StatCard label="Passed" value={countByInspectionStatus(assetList, INSPECTION_STATUSES.PASSED)} accent="green" />
        <StatCard label="Pending Inspection" value={countByInspectionStatus(assetList, INSPECTION_STATUSES.PENDING)} accent="amber" />
        <StatCard label="Failed / Quarantined" value={countByInspectionStatus(assetList, INSPECTION_STATUSES.FAILED)} accent="red" />
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Safety &amp; Receiving Inspection Tasks ({filteredAssets.length})</h2>
        </div>
        <FilterBar fields={FILTER_FIELDS} values={filterValues} onChange={handleFilterChange} />
        <DataTable columns={assetColumns} rows={filteredAssets} rowKey="assetId" emptyText="No inspection tasks match your filter." />
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Inspection Record History ({recordList.length})</h2>
        </div>
        <DataTable columns={recordColumns} rows={recordList} rowKey="inspectionId" emptyText="No inspections recorded yet." />
      </div>

      <RecordOutcomeModal asset={assetToInspect} hospitalList={hospitalList} recordTypes={INSPECTION_ONLY}
        onClose={() => setAssetToInspect(null)} onSaved={handleInspectionSaved} />
    </>
  );
}

export default SafetyInspectionsPage;
