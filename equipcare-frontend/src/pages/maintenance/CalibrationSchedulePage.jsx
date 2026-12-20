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
import { CALIBRATION_STATUSES } from '../../constants/inventory';
import {
  BIOMED_LOCKED_STATUSES,
  CALIBRATION_PAGE_ALL_LABEL,
  CALIBRATION_PAGE_FILTERS,
  CALIBRATION_PAGE_FILTER_OPTIONS,
  READINESS_FILTERS,
  RECORD_TYPES,
} from '../../constants/maintenance';
import { getStatusLabel } from '../../constants/statuses';
import { formatDate, formatDateTime, formatText } from '../../utils/format';
import { getLocationCode } from '../../utils/lookups';
import { assetMatchesSearch } from '../../utils/assetSearch';

const CALIBRATION_ONLY = [RECORD_TYPES.CALIBRATION];

const FILTER_FIELDS = [
  { name: 'search', label: 'Search', type: 'search', placeholder: 'Search Asset ID, Equipment, Serial, or Hospital...' },
  { name: 'calibration', label: 'Calibration', type: 'select', allLabel: CALIBRATION_PAGE_ALL_LABEL, options: CALIBRATION_PAGE_FILTER_OPTIONS },
];

// Asset ids of a list, so we can quickly ask "is this asset in the list?".
function collectAssetIds(assetList) {
  const assetIds = [];
  for (const asset of assetList) {
    assetIds.push(asset.assetId);
  }
  return assetIds;
}

/**
 * Calibration Schedule ("/maintenance/calibration"), ported from EquipCare_Updated/maintenance-team/calibration.*
 * Lists every asset that needs calibration, with a filter (All / Action needed / Valid / Expired),
 * a Calibrate window and the calibration record history.
 * "Due soon" and "overdue" come from the server's readiness filters, so React does no date maths itself.
 */
function CalibrationSchedulePage() {
  const { showToast } = useToast();
  const { hospitalList } = useHospitals();

  const [assetList, setAssetList] = useState([]);
  const [dueSoonIds, setDueSoonIds] = useState([]);
  const [overdueIds, setOverdueIds] = useState([]);
  const [recordList, setRecordList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [filterValues, setFilterValues] = useState({ search: '', calibration: CALIBRATION_PAGE_FILTERS.ALL });
  const [assetToCalibrate, setAssetToCalibrate] = useState(null);

  useEffect(() => {
    loadCalibrationData();
  }, []);

  async function loadCalibrationData() {
    try {
      setIsLoading(true);
      setLoadError('');
      const [allAssets, dueSoonAssets, overdueAssets, records] = await Promise.all([
        readinessService.getReadinessAssets(READINESS_FILTERS.ALL),
        readinessService.getReadinessAssets(READINESS_FILTERS.CALIBRATION_DUE_SOON),
        readinessService.getReadinessAssets(READINESS_FILTERS.CALIBRATION_OVERDUE),
        maintenanceService.getCalibrationRecords(),
      ]);
      setAssetList(allAssets.filter((asset) => asset.calibrationRequired));
      setDueSoonIds(collectAssetIds(dueSoonAssets));
      setOverdueIds(collectAssetIds(overdueAssets));
      setRecordList(records);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  // Needs calibration work: not VALID, or the server says it is due soon / overdue.
  function needsCalibration(asset) {
    if (asset.calibrationStatus !== CALIBRATION_STATUSES.VALID) {
      return true;
    }
    return dueSoonIds.includes(asset.assetId) || overdueIds.includes(asset.assetId);
  }

  function matchesCalibrationFilter(asset) {
    const chosenFilter = filterValues.calibration;
    if (chosenFilter === CALIBRATION_PAGE_FILTERS.NEED_ACTION) {
      return needsCalibration(asset);
    }
    if (chosenFilter === CALIBRATION_PAGE_FILTERS.VALID) {
      return !needsCalibration(asset);
    }
    if (chosenFilter === CALIBRATION_PAGE_FILTERS.EXPIRED) {
      return asset.calibrationStatus === CALIBRATION_STATUSES.EXPIRED;
    }
    return true;
  }

  function handleFilterChange(fieldName, newValue) {
    setFilterValues({ ...filterValues, [fieldName]: newValue });
  }

  function handleCalibrationSaved(savedRecord, recordType) {
    setAssetToCalibrate(null);
    showOutcomeToast(showToast, savedRecord, recordType);
    loadCalibrationData();
  }

  function renderAction(asset) {
    if (BIOMED_LOCKED_STATUSES.includes(asset.operationalStatus)) {
      return <span className="small-text muted-text">Locked ({getStatusLabel(asset.operationalStatus)})</span>;
    }
    if (needsCalibration(asset)) {
      return (
        <button type="button" className="btn btn-primary btn-xs" onClick={() => setAssetToCalibrate(asset)}>
          Calibrate &amp; Certify
        </button>
      );
    }
    return (
      <button type="button" className="btn btn-secondary btn-xs" onClick={() => setAssetToCalibrate(asset)}>
        Recalibrate / Flag
      </button>
    );
  }

  if (isLoading) {
    return <Loader text="Loading calibration schedule..." />;
  }

  if (loadError) {
    return <ErrorMessage message={loadError} onRetry={loadCalibrationData} />;
  }

  const filteredAssets = assetList.filter(
    (asset) => assetMatchesSearch(asset, filterValues.search, hospitalList) && matchesCalibrationFilter(asset)
  );
  const validCount = assetList.filter((asset) => !needsCalibration(asset)).length;

  const assetColumns = [
    { key: 'assetId', label: 'Asset ID', render: (asset) => <strong className="mono">{asset.assetId}</strong> },
    { key: 'equipmentName', label: 'Equipment' },
    { key: 'serialNumber', label: 'Serial #', render: (asset) => <span className="mono small-text">{asset.serialNumber}</span> },
    { key: 'hospital', label: 'Hospital', render: (asset) => getLocationCode(hospitalList, asset.currentHospitalId) },
    { key: 'operationalStatus', label: 'Op Status', render: (asset) => <StatusBadge status={asset.operationalStatus} /> },
    {
      key: 'dates',
      label: 'Last Cal → Next Due',
      render: (asset) => (
        <span className="small-text">
          {formatDate(asset.lastCalibrationDate)} → <strong className="mono">{formatDate(asset.nextCalibrationDate)}</strong>
        </span>
      ),
    },
    { key: 'calibrationStatus', label: 'Cal Status', render: (asset) => <StatusBadge status={asset.calibrationStatus} /> },
    { key: 'actions', label: 'Action', render: renderAction },
  ];

  const recordColumns = [
    { key: 'calibrationId', label: 'Record ID', render: (record) => <strong className="mono">{record.calibrationId}</strong> },
    { key: 'assetId', label: 'Asset ID', render: (record) => <span className="mono">{record.assetId}</span> },
    { key: 'equipmentName', label: 'Equipment', render: (record) => formatText(record.equipmentName) },
    { key: 'resultStatus', label: 'Result', render: (record) => <StatusBadge status={record.resultStatus} /> },
    { key: 'certificateNo', label: 'Certificate #', render: (record) => <span className="mono">{formatText(record.certificateNo)}</span> },
    { key: 'nextDueDate', label: 'Next Due', render: (record) => formatDate(record.nextDueDate) },
    { key: 'technicianId', label: 'Technician', render: (record) => formatText(record.technicianId) },
    { key: 'performedAt', label: 'Performed', render: (record) => <span className="small-text">{formatDateTime(record.performedAt)}</span> },
  ];

  return (
    <>
      <div className="callout callout-info">
        <span>
          <strong>Per-Unit Calibration Tracking:</strong> Units already calibrated and within tolerance show Recalibrate/Flag
          only; expired or due units require calibration verification before Inventory allocation or clinical use.
        </span>
      </div>

      <div className="kpi-grid">
        <StatCard label="Calibration Tracked" value={assetList.length} accent="navy" />
        <StatCard label="Valid & Active" value={validCount} accent="green" />
        <StatCard label="Due Soon" value={dueSoonIds.length} accent="amber" />
        <StatCard label="Overdue / Expired" value={overdueIds.length} accent="red" />
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Calibration Status by Physical Asset ({filteredAssets.length})</h2>
        </div>
        <FilterBar fields={FILTER_FIELDS} values={filterValues} onChange={handleFilterChange} />
        <DataTable columns={assetColumns} rows={filteredAssets} rowKey="assetId" emptyText="No calibration units match your filter." />
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Calibration Record History ({recordList.length})</h2>
        </div>
        <DataTable columns={recordColumns} rows={recordList} rowKey="calibrationId" emptyText="No calibration recorded yet." />
      </div>

      <RecordOutcomeModal asset={assetToCalibrate} hospitalList={hospitalList} recordTypes={CALIBRATION_ONLY}
        onClose={() => setAssetToCalibrate(null)} onSaved={handleCalibrationSaved} />
    </>
  );
}

export default CalibrationSchedulePage;
