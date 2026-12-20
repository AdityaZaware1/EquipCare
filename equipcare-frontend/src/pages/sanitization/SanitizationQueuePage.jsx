import { useEffect, useState } from 'react';
import DataTable from '../../components/common/DataTable';
import FilterBar from '../../components/common/FilterBar';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import AssetDetailsDrawer from '../../components/domain/AssetDetailsDrawer';
import SanitizeModal from '../../components/domain/SanitizeModal';
import { buildPendingAssetColumns, buildRequestColumns } from './sanitizationColumns';
import { buildCertifiedMessage, buildTargetFromAsset, buildTargetFromRequest } from './sanitizationHelpers';
import * as sanitizationService from '../../services/sanitizationService';
import { useHospitals } from '../../hooks/useHospitals';
import { useToast } from '../../hooks/useToast';
import { assetMatchesSearch } from '../../utils/assetSearch';

const FILTER_FIELDS = [
  { name: 'search', label: 'Search', type: 'search', placeholder: 'Search Asset ID, Equipment, Serial or Hospital...' },
];

/**
 * Cleaning & Sanitization Queue ("/sanitization/queue"), ported from EquipCare_Updated/sanitization-team/sanitization-queue.html.
 * Data from GET /api/maintenance/sanitization/queue: open requests + assets waiting for sanitization.
 * "Sanitize & Certify" opens the Sanitize window; the server issues the certificate and clears the asset.
 * The prototype's "Run Auto-Scheduler" button and rental-fleet table are not here: a device is sanitized after every
 * use and every return, so no timed cleaning cycle is needed (docs/phase-7-api-contract.md section 0), and rentals are assets now.
 */
function SanitizationQueuePage() {
  const { showToast } = useToast();
  const { hospitalList } = useHospitals();

  const [openRequestList, setOpenRequestList] = useState([]);
  const [pendingAssetList, setPendingAssetList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [filterValues, setFilterValues] = useState({ search: '' });

  const [sanitizeTarget, setSanitizeTarget] = useState(null);
  const [selectedAssetId, setSelectedAssetId] = useState(null);

  useEffect(() => {
    loadQueue();
  }, []);

  async function loadQueue() {
    try {
      setIsLoading(true);
      setLoadError('');
      const queue = await sanitizationService.getSanitizationQueue();
      setOpenRequestList(queue.openRequests);
      setPendingAssetList(queue.assetsPending);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function handleFilterChange(fieldName, newValue) {
    setFilterValues({ ...filterValues, [fieldName]: newValue });
  }

  function handleCertified(certificate) {
    setSanitizeTarget(null);
    showToast(buildCertifiedMessage(certificate));
    loadQueue();
  }

  function renderRequestActions(request) {
    return (
      <button type="button" className="btn btn-primary btn-xs"
        onClick={() => setSanitizeTarget(buildTargetFromRequest(request, hospitalList))}>
        Sanitize &amp; Certify
      </button>
    );
  }

  function renderAssetActions(asset) {
    return (
      <div className="table-actions">
        <button type="button" className="btn btn-secondary btn-xs" onClick={() => setSelectedAssetId(asset.assetId)}>Details</button>
        <button type="button" className="btn btn-primary btn-xs" onClick={() => setSanitizeTarget(buildTargetFromAsset(asset, hospitalList))}>
          Sanitize &amp; Clear
        </button>
      </div>
    );
  }

  function renderContent() {
    if (isLoading) {
      return <Loader text="Loading sanitization queue..." />;
    }
    if (loadError) {
      return <ErrorMessage message={loadError} onRetry={loadQueue} />;
    }

    const filteredAssets = pendingAssetList.filter((asset) => assetMatchesSearch(asset, filterValues.search, hospitalList));

    return (
      <>
        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Open Sanitization Requests ({openRequestList.length})</h2>
          </div>
          <DataTable columns={buildRequestColumns(hospitalList, renderRequestActions)} rows={openRequestList} rowKey="requestId"
            emptyText="No sanitization requests in queue." />
        </div>

        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Assets Pending Sanitization ({filteredAssets.length})</h2>
          </div>
          <FilterBar fields={FILTER_FIELDS} values={filterValues} onChange={handleFilterChange} />
          <DataTable columns={buildPendingAssetColumns(hospitalList, renderAssetActions)} rows={filteredAssets} rowKey="assetId"
            emptyText="No equipment currently awaiting sanitization." />
        </div>
      </>
    );
  }

  return (
    <>
      <div className="callout callout-teal">
        <span>
          <strong>Cleaner Workflow:</strong> Certifying a unit clears its sanitization, issues a Sanitization Certificate and
          notifies the owning Hospital Manager and Centralized Inventory.
        </span>
      </div>

      <div className="callout callout-info">
        <span>
          <strong>No timed cleaning cycle:</strong> Every device comes into this queue after each use and each rental
          return, so there is no separate auto-scheduler for sanitization.
        </span>
      </div>

      {renderContent()}

      <SanitizeModal target={sanitizeTarget} onClose={() => setSanitizeTarget(null)} onSaved={handleCertified} />

      <AssetDetailsDrawer assetId={selectedAssetId} hospitalList={hospitalList} onClose={() => setSelectedAssetId(null)}
        onUpdated={loadQueue} />
    </>
  );
}

export default SanitizationQueuePage;
