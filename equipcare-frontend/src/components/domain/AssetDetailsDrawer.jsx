import { useEffect, useState } from 'react';
import Drawer from '../common/Drawer';
import Tabs from '../common/Tabs';
import Modal from '../common/Modal';
import Loader from '../common/Loader';
import ErrorMessage from '../common/ErrorMessage';
import StatusBadge from '../common/StatusBadge';
import AssetEditForm from './AssetEditForm';
import AssetReclassifyForm from './AssetReclassifyForm';
import AssetRetireForm from './AssetRetireForm';
import * as assetService from '../../services/assetService';
import { useToast } from '../../hooks/useToast';
import { OUT_OF_SERVICE_STATUSES } from '../../constants/inventory';
import { getStatusLabel } from '../../constants/statuses';
import { formatCurrency, formatDate, formatDateTime, formatText, formatYesNo } from '../../utils/format';
import { getLocationCode, getLocationName } from '../../utils/lookups';
import './AssetDetailsDrawer.css';

const DRAWER_TABS = {
  BASIC: 'basic',
  SAFETY: 'safety',
  HISTORY: 'history',
};

// Which action modal is open (null = none).
const ACTIONS = {
  EDIT: 'edit',
  RECLASSIFY: 'reclassify',
  RETIRE: 'retire',
};

// One "label + value" box inside a .kv-grid.
function KeyValue({ label, children }) {
  return (
    <div className="kv-item">
      <div className="kv-label">{label}</div>
      <div className="kv-val">{children}</div>
    </div>
  );
}

// "2026-01-10 / 2026-04-10" style text for last / next dates.
function formatDatePair(firstDate, secondDate) {
  return formatDate(firstDate) + ' / ' + formatDate(secondDate);
}

// "Every 90 days" or "—".
function formatInterval(days) {
  if (!days) {
    return '—';
  }
  return 'Every ' + days + ' days';
}

/**
 * The asset details panel (slides in from the right).
 * Ported from the prototype's openAssetDetailsDrawer (EquipCare_Updated/shared/core.js).
 * Loads the asset and its history from the API every time it opens.
 *
 * Usage:
 *   <AssetDetailsDrawer assetId={selectedAssetId} hospitalList={hospitalList} canManage
 *     onClose={() => setSelectedAssetId(null)} onUpdated={reloadAssets} />
 *
 * Props:
 *   assetId      -> the asset to show (null = drawer closed)
 *   hospitalList -> hospitals, to show names instead of IDs
 *   canManage    -> true for the Inventory Manager: shows Edit / Reclassify / Retire buttons
 *   onClose      -> called when the drawer is closed
 *   onUpdated    -> called after the asset was changed, so the page can reload its list
 */
function AssetDetailsDrawerContent({ assetId, hospitalList, canManage, onClose, onUpdated }) {
  const { showToast } = useToast();

  const [asset, setAsset] = useState(null);
  const [historyList, setHistoryList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [activeTab, setActiveTab] = useState(DRAWER_TABS.BASIC);
  const [openAction, setOpenAction] = useState(null);

  useEffect(() => {
    if (!assetId) {
      return;
    }
    loadAssetDetails(assetId);
  }, [assetId]);

  async function loadAssetDetails(assetIdToLoad) {
    try {
      setIsLoading(true);
      setLoadError('');
      const [loadedAsset, loadedHistory] = await Promise.all([
        assetService.getAssetById(assetIdToLoad),
        assetService.getAssetHistory(assetIdToLoad),
      ]);
      setAsset(loadedAsset);
      setHistoryList(loadedHistory);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function closeActionModal() {
    setOpenAction(null);
  }

  // Called by the Edit / Reclassify / Retire forms after the server saved the change.
  function handleAssetChanged(updatedAsset, successText) {
    closeActionModal();
    showToast(successText + ' ' + updatedAsset.assetId);
    loadAssetDetails(updatedAsset.assetId);
    if (onUpdated) {
      onUpdated();
    }
  }

  function renderSafetyCallout() {
    if (asset.maintenanceBlocked) {
      return (
        <div className="callout callout-warn">
          <span>
            <strong>Safety Clearance: BLOCKED</strong> — excluded from allocation and clinical use until maintenance,
            calibration, inspection and sanitization are cleared.
          </span>
          <StatusBadge status={asset.operationalStatus} />
        </div>
      );
    }
    return (
      <div className="callout callout-teal">
        <span>
          <strong>Safety Clearance: CLEARED</strong> — all required checks are valid.
        </span>
        <StatusBadge status={asset.operationalStatus} />
      </div>
    );
  }

  function renderReserveFlag() {
    if (!asset.emergencyReserve) {
      return 'No';
    }
    return 'YES (' + getLocationCode(hospitalList, asset.designatedReserveHospitalId) + ')';
  }

  function renderBasicTab() {
    const isOutOfService = OUT_OF_SERVICE_STATUSES.includes(asset.operationalStatus);
    const showActions = canManage && !isOutOfService;

    return (
      <div className="list-stack">
        <div className="card">
          <div className="card-body">
            <div className="asset-drawer-section-title">A. Basic Information</div>
            <div className="kv-grid">
              <KeyValue label="Asset ID"><span className="mono">{asset.assetId}</span></KeyValue>
              <KeyValue label="Category">{asset.categoryName}</KeyValue>
              <KeyValue label="Equipment Name">{asset.equipmentName}</KeyValue>
              <KeyValue label="Manufacturer & Model">{asset.manufacturer + ' • ' + asset.modelNumber}</KeyValue>
              <KeyValue label="Serial Number"><span className="mono">{asset.serialNumber}</span></KeyValue>
              <KeyValue label="Purchase Date">{formatDate(asset.purchaseDate)}</KeyValue>
              <KeyValue label="Purchase Cost">{formatCurrency(asset.purchaseCost)}</KeyValue>
              <KeyValue label="Supplier">{formatText(asset.supplierName)}</KeyValue>
              <KeyValue label="Warranty Expiry">{formatDate(asset.warrantyExpiryDate)}</KeyValue>
              <KeyValue label="Invoice / PO Reference">{formatText(asset.invoiceReference)}</KeyValue>
            </div>
          </div>
        </div>

        <div className="card">
          <div className="card-body">
            <div className="asset-drawer-section-title">B. Current Assignment &amp; Custody</div>
            <div className="kv-grid">
              <KeyValue label="Current Hospital">{getLocationName(hospitalList, asset.currentHospitalId)}</KeyValue>
              <KeyValue label="Physical Location">{formatText(asset.locationLabel)}</KeyValue>
              <KeyValue label="Pool Classification"><StatusBadge status={asset.poolType} /></KeyValue>
              <KeyValue label="Emergency Reserve Flag">{renderReserveFlag()}</KeyValue>
              <KeyValue label="Shareable / Rentable">{formatYesNo(asset.shareable) + ' / ' + formatYesNo(asset.rentable)}</KeyValue>
              <KeyValue label="Custody Status"><StatusBadge status={asset.custodyStatus} /></KeyValue>
            </div>
          </div>
        </div>

        {showActions && (
          <div className="asset-drawer-actions">
            <button type="button" className="btn btn-secondary btn-sm" onClick={() => setOpenAction(ACTIONS.EDIT)}>
              Edit Location / Condition
            </button>
            <button type="button" className="btn btn-navy btn-sm" onClick={() => setOpenAction(ACTIONS.RECLASSIFY)}>
              Reclassify Pool / Reserve
            </button>
            <button type="button" className="btn btn-danger btn-sm" onClick={() => setOpenAction(ACTIONS.RETIRE)}>
              Retire Equipment
            </button>
          </div>
        )}
      </div>
    );
  }

  function renderSafetyTab() {
    return (
      <div className="card">
        <div className="card-body">
          <div className="kv-grid">
            <KeyValue label="Operational Status"><StatusBadge status={asset.operationalStatus} /></KeyValue>
            <KeyValue label="Condition"><StatusBadge status={asset.condition} /></KeyValue>
            <KeyValue label="Maintenance Status"><StatusBadge status={asset.maintenanceStatus} /></KeyValue>
            <KeyValue label="Maintenance Required">{formatYesNo(asset.maintenanceRequired)}</KeyValue>
            <KeyValue label="Maintenance Interval">{formatInterval(asset.maintenanceIntervalDays)}</KeyValue>
            <KeyValue label="Last / Next Maintenance">{formatDatePair(asset.lastMaintenanceDate, asset.nextMaintenanceDate)}</KeyValue>
            <KeyValue label="Calibration Status"><StatusBadge status={asset.calibrationStatus} /></KeyValue>
            <KeyValue label="Calibration Required">{formatYesNo(asset.calibrationRequired)}</KeyValue>
            <KeyValue label="Calibration Interval">{formatInterval(asset.calibrationIntervalDays)}</KeyValue>
            <KeyValue label="Last / Next Calibration">{formatDatePair(asset.lastCalibrationDate, asset.nextCalibrationDate)}</KeyValue>
            <KeyValue label="Inspection Status"><StatusBadge status={asset.inspectionStatus} /></KeyValue>
            <KeyValue label="Last Inspection">{formatDate(asset.lastInspectionDate)}</KeyValue>
            <KeyValue label="Sanitization Status"><StatusBadge status={asset.sanitizationStatus} /></KeyValue>
            <KeyValue label="Last Sanitized">{formatDate(asset.lastSanitizedDate)}</KeyValue>
          </div>
        </div>
      </div>
    );
  }

  // "HOSP-001 → HOSP-002", or just the destination, or "Central".
  function renderHistoryRoute(historyEntry) {
    const destination = getLocationCode(hospitalList, historyEntry.toHospitalId);
    if (!historyEntry.fromHospitalId) {
      return destination;
    }
    return getLocationCode(hospitalList, historyEntry.fromHospitalId) + ' → ' + destination;
  }

  function renderHistoryTab() {
    if (historyList.length === 0) {
      return <div className="empty-state">No history recorded yet.</div>;
    }
    return (
      <div className="list-stack">
        {historyList.map((historyEntry) => (
          <div key={historyEntry.historyId} className="alert-row info">
            <div>
              <div className="asset-drawer-history-title">
                {getStatusLabel(historyEntry.eventType)}
                {historyEntry.referenceId && <span className="mono muted-text"> ({historyEntry.referenceId})</span>}
              </div>
              <div className="small-text muted-text">{formatText(historyEntry.notes)}</div>
              <div className="small-text">
                By {formatText(historyEntry.performedBy)} • {renderHistoryRoute(historyEntry)}
              </div>
            </div>
            <span className="mono small-text">{formatDateTime(historyEntry.eventAt)}</span>
          </div>
        ))}
      </div>
    );
  }

  function renderContent() {
    if (isLoading && !asset) {
      return <Loader text="Loading asset details..." />;
    }
    if (loadError) {
      return <ErrorMessage message={loadError} onRetry={() => loadAssetDetails(assetId)} />;
    }
    if (!asset) {
      return null;
    }

    const tabList = [
      { key: DRAWER_TABS.BASIC, label: 'Basic & Assignment' },
      { key: DRAWER_TABS.SAFETY, label: 'Safety & Maintenance' },
      { key: DRAWER_TABS.HISTORY, label: 'Full History (' + historyList.length + ')' },
    ];

    return (
      <div className="asset-drawer-content">
        {renderSafetyCallout()}
        <Tabs tabList={tabList} activeKey={activeTab} onChange={setActiveTab} className="asset-drawer-tabs" />
        {activeTab === DRAWER_TABS.BASIC && renderBasicTab()}
        {activeTab === DRAWER_TABS.SAFETY && renderSafetyTab()}
        {activeTab === DRAWER_TABS.HISTORY && renderHistoryTab()}
      </div>
    );
  }

  let drawerTitle = assetId;
  if (asset) {
    drawerTitle = asset.assetId + ' — ' + asset.equipmentName;
  }

  return (
    <>
      <Drawer isOpen={Boolean(assetId)} kicker="ASSET RECORD • CENTRAL ORGANIZATION" title={drawerTitle} onClose={onClose}>
        {renderContent()}
      </Drawer>

      {asset && (
        <>
          <Modal title={'Edit ' + asset.assetId} isOpen={openAction === ACTIONS.EDIT} onClose={closeActionModal}>
            <AssetEditForm asset={asset} onCancel={closeActionModal}
              onSaved={(updatedAsset) => handleAssetChanged(updatedAsset, 'Updated')} />
          </Modal>

          <Modal title={'Reclassify Pool — ' + asset.assetId} isOpen={openAction === ACTIONS.RECLASSIFY} onClose={closeActionModal}>
            <AssetReclassifyForm asset={asset} hospitalList={hospitalList} onCancel={closeActionModal}
              onSaved={(updatedAsset) => handleAssetChanged(updatedAsset, 'Reclassified')} />
          </Modal>

          <Modal title={'Retire ' + asset.assetId} isOpen={openAction === ACTIONS.RETIRE} onClose={closeActionModal}>
            <AssetRetireForm asset={asset} onCancel={closeActionModal}
              onSaved={(updatedAsset) => handleAssetChanged(updatedAsset, 'Retired')} />
          </Modal>
        </>
      )}
    </>
  );
}

// The real component. key={assetId} makes React start a fresh drawer (empty data, first tab)
// every time a different asset is opened, so we never show the old asset by mistake.
function AssetDetailsDrawer({ assetId, hospitalList, canManage = false, onClose, onUpdated }) {
  return (
    <AssetDetailsDrawerContent
      key={assetId}
      assetId={assetId}
      hospitalList={hospitalList}
      canManage={canManage}
      onClose={onClose}
      onUpdated={onUpdated}
    />
  );
}

export default AssetDetailsDrawer;
