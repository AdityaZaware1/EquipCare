import { useEffect, useState } from 'react';
import Drawer from '../common/Drawer';
import DataTable from '../common/DataTable';
import KeyValue from '../common/KeyValue';
import Loader from '../common/Loader';
import ErrorMessage from '../common/ErrorMessage';
import StatusBadge from '../common/StatusBadge';
import TimelineStepper from '../common/TimelineStepper';
import * as transferService from '../../services/transferService';
import { TRANSFER_STATUSES } from '../../constants/sharing';
import { formatCurrency, formatDate, formatDateTime, formatText } from '../../utils/format';
import { getLocationCode, getLocationName } from '../../utils/lookups';
import './TransferDetailsDrawer.css';

// Statuses where the transfer stopped early, so the timeline shows no "next" step.
const STOPPED_STATUSES = [TRANSFER_STATUSES.CANCELLED, TRANSFER_STATUSES.EXCEPTION];

const ASSET_COLUMNS = [
  { key: 'assetId', label: 'Asset ID', render: (asset) => <strong className="mono">{asset.assetId}</strong> },
  { key: 'serialNumber', label: 'Serial Number', render: (asset) => <span className="mono">{asset.serialNumber}</span> },
  { key: 'equipmentName', label: 'Equipment' },
];

// "2026-12-18 / 2026-12-19" style text for two dates.
function formatDatePair(firstDate, secondDate) {
  return formatDate(firstDate) + ' / ' + formatDate(secondDate);
}

// "Metro City General Hospital (MCGH)" or "Central Warehouse (CENTRAL)".
function formatLocation(hospitalList, hospitalId) {
  return getLocationName(hospitalList, hospitalId) + ' (' + getLocationCode(hospitalList, hospitalId) + ')';
}

/**
 * The transfer tracking panel (slides in from the right).
 * Ported from the prototype's openTransferDetailsDrawer (EquipCare_Updated/shared/core.js),
 * plus the timeline that the API sends in TransferResponse.timeline.
 * Loads the transfer from GET /api/inventory/transfers/{transferId} every time it opens.
 *
 * Props:
 *   transferId   -> the transfer to show (null = drawer closed)
 *   hospitalList -> hospitals, to show names instead of IDs
 *   onClose      -> called when the drawer is closed
 */
function TransferDetailsDrawerContent({ transferId, hospitalList, onClose }) {
  const [transfer, setTransfer] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  useEffect(() => {
    if (!transferId) {
      return;
    }
    loadTransfer(transferId);
  }, [transferId]);

  async function loadTransfer(transferIdToLoad) {
    try {
      setIsLoading(true);
      setLoadError('');
      const loadedTransfer = await transferService.getTransferById(transferIdToLoad);
      setTransfer(loadedTransfer);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function renderReceivedBy() {
    if (transfer.receivedBy) {
      return transfer.receivedBy;
    }
    return 'Pending Hospital Confirmation';
  }

  function renderException() {
    if (!transfer.exceptionType && !transfer.exceptionReason) {
      return null;
    }
    return (
      <div className="callout callout-danger">
        <span>
          <strong>Exception{transfer.exceptionType && ' (' + transfer.exceptionType + ')'}:</strong>{' '}
          {formatText(transfer.exceptionReason)}
        </span>
      </div>
    );
  }

  function renderContent() {
    if (isLoading && !transfer) {
      return <Loader text="Loading transfer..." />;
    }
    if (loadError) {
      return <ErrorMessage message={loadError} onRetry={() => loadTransfer(transferId)} />;
    }
    if (!transfer) {
      return null;
    }

    return (
      <div className="transfer-drawer-content">
        <div className="callout callout-info">
          <span>
            <strong>Route:</strong> {formatLocation(hospitalList, transfer.sourceHospitalId)} →{' '}
            {formatLocation(hospitalList, transfer.destinationHospitalId)}
          </span>
          <StatusBadge status={transfer.status} />
        </div>

        <TimelineStepper stepList={transfer.timeline} isStopped={STOPPED_STATUSES.includes(transfer.status)} />

        <div className="card">
          <div className="card-body">
            <div className="kv-grid">
              <KeyValue label="Transfer / Allocation">
                <span className="mono">{transfer.transferId} / {transfer.allocationId}</span>
              </KeyValue>
              <KeyValue label="Request Ref"><span className="mono">{formatText(transfer.requestId)}</span></KeyValue>
              <KeyValue label="Equipment">{formatText(transfer.equipmentName)}</KeyValue>
              <KeyValue label="Status"><StatusBadge status={transfer.status} /></KeyValue>
              <KeyValue label="Logistics Employee">{formatText(transfer.logisticsUserId)}</KeyValue>
              <KeyValue label="Vehicle">{formatText(transfer.vehicleDetails)}</KeyValue>
              <KeyValue label="Pickup / Dispatch">{formatDatePair(transfer.pickupDate, transfer.dispatchedAt)}</KeyValue>
              <KeyValue label="Expected Delivery">{formatDate(transfer.expectedDeliveryDate)}</KeyValue>
              <KeyValue label="Delivered At">{formatDateTime(transfer.deliveredAt)}</KeyValue>
              <KeyValue label="Delivery Condition">{formatText(transfer.deliveryCondition)}</KeyValue>
              <KeyValue label="Transport Cost">{formatCurrency(transfer.transportCost)}</KeyValue>
              <KeyValue label="Received At">{formatDateTime(transfer.receivedAt)}</KeyValue>
              <KeyValue label="Receiving Condition">{formatText(transfer.receivingCondition)}</KeyValue>
              <KeyValue label="Received By">{renderReceivedBy()}</KeyValue>
            </div>
            {transfer.receiptNotes && (
              <div className="small-text transfer-drawer-notes">
                <strong>Receipt Notes:</strong> {transfer.receiptNotes}
              </div>
            )}
          </div>
        </div>

        {renderException()}

        <div className="card">
          <div className="card-header">
            <h3 className="card-title">Assets in this Transfer ({transfer.assets.length})</h3>
          </div>
          <DataTable columns={ASSET_COLUMNS} rows={transfer.assets} rowKey="assetId" emptyText="No assets listed." />
        </div>
      </div>
    );
  }

  return (
    <Drawer isOpen={Boolean(transferId)} kicker="TRANSFER TRACKING" title={formatText(transferId)} onClose={onClose}>
      {renderContent()}
    </Drawer>
  );
}

// The real component. key={transferId} makes React start a fresh drawer every time
// a different transfer is opened, so we never show the old transfer by mistake.
function TransferDetailsDrawer({ transferId, hospitalList, onClose }) {
  return <TransferDetailsDrawerContent key={transferId} transferId={transferId} hospitalList={hospitalList} onClose={onClose} />;
}

export default TransferDetailsDrawer;
