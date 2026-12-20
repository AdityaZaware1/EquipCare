import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import DataTable from '../../components/common/DataTable';
import Modal from '../../components/common/Modal';
import StatCard from '../../components/common/StatCard';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import AssetDetailsDrawer from '../../components/domain/AssetDetailsDrawer';
import MarkInUseForm from './MarkInUseForm';
import StopUsingForm from './StopUsingForm';
import RaiseTicketForm from '../../components/domain/RaiseTicketForm';
import SanitizationRequestForm from '../../components/domain/SanitizationRequestForm';
import * as assetService from '../../services/assetService';
import { useAuth } from '../../hooks/useAuth';
import { useHospitals } from '../../hooks/useHospitals';
import { useToast } from '../../hooks/useToast';
import {
  EQUIPMENT_FILTER_PARAMS,
  OPERATIONAL_STATUSES,
  OPERATIONAL_STATUS_OPTIONS,
  OUT_OF_SERVICE_STATUSES,
  POOL_TYPES,
  SANITIZATION_STATUSES,
  USABLE_CONDITIONS,
  USAGE_ACTIONS,
} from '../../constants/inventory';
import { getStatusLabel } from '../../constants/statuses';
import { ASSET_TABLE_PAGE_SIZE } from '../../constants/uiSettings';
import { getLocationCode, getLocationName } from '../../utils/lookups';
import { formatText } from '../../utils/format';
import './HospitalInventoryPage.css';

// Which modal is open (null = none).
const USAGE_MODALS = {
  MARK_IN_USE: 'markInUse',
  STOP_USING: 'stopUsing',
  RAISE_TICKET: 'raiseTicket',
  REQUEST_SANITIZATION: 'requestSanitization',
};

// Statuses offered in the filter: everything except retired / lost.
const STATUS_FILTER_OPTIONS = OPERATIONAL_STATUS_OPTIONS.filter((status) => !OUT_OF_SERVICE_STATUSES.includes(status));

function countByStatus(assetList, status) {
  return assetList.filter((asset) => asset.operationalStatus === status).length;
}

// The "Mark In Use" button is only shown when it can work (the server still checks again).
function canStartUse(asset) {
  return (
    asset.operationalStatus === OPERATIONAL_STATUSES.AVAILABLE &&
    asset.poolType !== POOL_TYPES.RENTAL_POOL &&
    !asset.maintenanceBlocked &&
    asset.sanitizationStatus === SANITIZATION_STATUSES.CERTIFIED_CLEAN &&
    USABLE_CONDITIONS.includes(asset.condition)
  );
}

function canStopUse(asset) {
  return asset.operationalStatus === OPERATIONAL_STATUSES.IN_USE && asset.poolType !== POOL_TYPES.RENTAL_POOL;
}

/**
 * My Hospital Inventory ("/hospital/inventory"), ported from EquipCare_Updated/hospital-manager/inventory.*
 * Shows the equipment in this branch's custody. The manager can mark an asset In Use and later release it,
 * raise a maintenance ticket for a faulty unit, or ask the Sanitization Team to clean a unit (Phase 4).
 * The server only returns assets of the manager's own hospital.
 */
function HospitalInventoryPage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const { hospitalList } = useHospitals();
  const [searchParams] = useSearchParams();

  const [assetList, setAssetList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [statusFilter, setStatusFilter] = useState(searchParams.get(EQUIPMENT_FILTER_PARAMS.STATUS) || '');

  const [selectedAssetId, setSelectedAssetId] = useState(null);
  const [assetForUsage, setAssetForUsage] = useState(null);
  const [openModal, setOpenModal] = useState(null);

  useEffect(() => {
    loadAssets(user.hospitalId);
  }, [user.hospitalId]);

  async function loadAssets(hospitalId) {
    try {
      setIsLoading(true);
      setLoadError('');
      const assets = await assetService.getAssets({ hospitalId });
      // Retired and lost units are no longer part of the branch custody.
      const activeAssets = assets.filter((asset) => !OUT_OF_SERVICE_STATUSES.includes(asset.operationalStatus));
      setAssetList(activeAssets);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function openUsageModal(modalName, asset) {
    setAssetForUsage(asset);
    setOpenModal(modalName);
  }

  function closeUsageModal() {
    setOpenModal(null);
    setAssetForUsage(null);
  }

  function reloadAssets() {
    loadAssets(user.hospitalId);
  }

  function handleMarkedInUse(updatedAsset) {
    closeUsageModal();
    showToast(updatedAsset.assetId + ' is now In Use.');
    reloadAssets();
  }

  function handleReleased(updatedAsset, action) {
    closeUsageModal();
    if (action === USAGE_ACTIONS.RELEASE_FOR_SANITIZATION) {
      showToast(updatedAsset.assetId + ' ended use and is queued for Cleaner Sanitization.');
    } else {
      showToast(updatedAsset.assetId + ' marked Not In Use (Available).');
    }
    reloadAssets();
  }

  function handleTicketRaised(createdTicket) {
    closeUsageModal();
    showToast('Maintenance ticket ' + createdTicket.ticketId + ' raised for ' + createdTicket.assetId + '.');
    reloadAssets();
  }

  function handleSanitizationRequested(createdRequest) {
    closeUsageModal();
    showToast('Sanitization request ' + createdRequest.requestId + ' sent to the Sanitization Team.');
  }

  let filteredAssets = assetList;
  if (statusFilter) {
    filteredAssets = assetList.filter((asset) => asset.operationalStatus === statusFilter);
  }

  const availableCount = countByStatus(assetList, OPERATIONAL_STATUSES.AVAILABLE);
  const inUseCount = countByStatus(assetList, OPERATIONAL_STATUSES.IN_USE);
  const otherCount = assetList.length - availableCount - inUseCount;

  const columns = [
    { key: 'assetId', label: 'Asset ID', render: (asset) => <strong className="mono">{asset.assetId}</strong> },
    { key: 'equipmentName', label: 'Equipment' },
    { key: 'serialNumber', label: 'Serial Number', render: (asset) => <span className="mono">{asset.serialNumber}</span> },
    { key: 'poolType', label: 'Pool', render: (asset) => <StatusBadge status={asset.poolType} /> },
    { key: 'locationLabel', label: 'Location / Ward', render: (asset) => formatText(asset.locationLabel) },
    { key: 'operationalStatus', label: 'Op Status', render: (asset) => <StatusBadge status={asset.operationalStatus} /> },
    {
      key: 'safety',
      label: 'Safety',
      render: (asset) => {
        if (asset.maintenanceBlocked) {
          return <span className="pill pill-red">Blocked</span>;
        }
        return <span className="pill pill-green">Cleared</span>;
      },
    },
    { key: 'sanitizationStatus', label: 'Sanitization', render: (asset) => <StatusBadge status={asset.sanitizationStatus} /> },
    {
      key: 'actions',
      label: 'Action',
      render: (asset) => (
        <div className="table-actions hospital-inventory-row-actions">
          {canStartUse(asset) && (
            <button type="button" className="btn btn-primary btn-xs" onClick={() => openUsageModal(USAGE_MODALS.MARK_IN_USE, asset)}>
              Mark In Use
            </button>
          )}
          {canStopUse(asset) && (
            <button type="button" className="btn btn-secondary btn-xs" onClick={() => openUsageModal(USAGE_MODALS.STOP_USING, asset)}>
              Stop Using
            </button>
          )}
          <button type="button" className="btn btn-secondary btn-xs" onClick={() => openUsageModal(USAGE_MODALS.RAISE_TICKET, asset)}>
            Raise Ticket
          </button>
          <button type="button" className="btn btn-secondary btn-xs"
            onClick={() => openUsageModal(USAGE_MODALS.REQUEST_SANITIZATION, asset)}>
            Request Sanitization
          </button>
          <button type="button" className="btn btn-secondary btn-xs" onClick={() => setSelectedAssetId(asset.assetId)}>
            Details
          </button>
        </div>
      ),
    },
  ];

  const hospitalName = getLocationName(hospitalList, user.hospitalId);
  const hospitalCode = getLocationCode(hospitalList, user.hospitalId);

  return (
    <>
      <div className="callout callout-info">
        <span>
          <strong>Branch Custody &amp; Usage ({hospitalName}):</strong> Your hospital can mark any <strong>Fixed Reserve</strong> or{' '}
          <strong>Internal Sharing</strong> asset as <strong>In Use</strong> for local patient care (automatically blocking
          cross-branch allocation while in use), or <strong>Not In Use</strong> when finished.
        </span>
      </div>

      <div className="kpi-grid">
        <StatCard label="Total Custody" value={assetList.length} accent="navy" />
        <StatCard label="Available" value={availableCount} accent="green" />
        <StatCard label="Currently In Use" value={inUseCount} accent="blue" />
        <StatCard label="Reserved / Maint" value={otherCount} accent="amber" />
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">{hospitalCode} Equipment Custody ({filteredAssets.length})</h2>
          <select aria-label="Filter by status" className="hospital-inventory-status-filter" value={statusFilter}
            onChange={(event) => setStatusFilter(event.target.value)}>
            <option value="">All Statuses</option>
            {STATUS_FILTER_OPTIONS.map((status) => (
              <option key={status} value={status}>{getStatusLabel(status)}</option>
            ))}
          </select>
        </div>

        {isLoading && <Loader text="Loading branch equipment..." />}
        {loadError && (
          <div className="card-body">
            <ErrorMessage message={loadError} onRetry={reloadAssets} />
          </div>
        )}
        {!isLoading && !loadError && (
          <DataTable columns={columns} rows={filteredAssets} rowKey="assetId" pageSize={ASSET_TABLE_PAGE_SIZE}
            emptyText="No branch equipment matches your filter." />
        )}
      </div>

      <AssetDetailsDrawer
        assetId={selectedAssetId}
        hospitalList={hospitalList}
        onClose={() => setSelectedAssetId(null)}
        onUpdated={reloadAssets}
      />

      {assetForUsage && (
        <>
          <Modal title={'Mark Equipment In Use — ' + assetForUsage.assetId} isOpen={openModal === USAGE_MODALS.MARK_IN_USE}
            onClose={closeUsageModal}>
            <MarkInUseForm asset={assetForUsage} onSaved={handleMarkedInUse} onCancel={closeUsageModal} />
          </Modal>
          <Modal title={'Stop Using Equipment — ' + assetForUsage.assetId} isOpen={openModal === USAGE_MODALS.STOP_USING}
            onClose={closeUsageModal}>
            <StopUsingForm asset={assetForUsage} onSaved={handleReleased} onCancel={closeUsageModal} />
          </Modal>
          <Modal title={'Raise Maintenance Ticket — ' + assetForUsage.assetId} isOpen={openModal === USAGE_MODALS.RAISE_TICKET}
            onClose={closeUsageModal}>
            <RaiseTicketForm asset={assetForUsage} locationName={hospitalName} onSaved={handleTicketRaised} onCancel={closeUsageModal} />
          </Modal>
          <Modal title={'Request Sanitization — ' + assetForUsage.assetId} isOpen={openModal === USAGE_MODALS.REQUEST_SANITIZATION}
            onClose={closeUsageModal}>
            <SanitizationRequestForm asset={assetForUsage} locationName={hospitalName} onSaved={handleSanitizationRequested}
              onCancel={closeUsageModal} />
          </Modal>
        </>
      )}
    </>
  );
}

export default HospitalInventoryPage;
