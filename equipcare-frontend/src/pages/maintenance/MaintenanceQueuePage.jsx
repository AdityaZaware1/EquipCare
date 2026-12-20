import { useEffect, useState } from 'react';
import DataTable from '../../components/common/DataTable';
import Modal from '../../components/common/Modal';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import AssetDetailsDrawer from '../../components/domain/AssetDetailsDrawer';
import RecordOutcomeModal from '../../components/domain/RecordOutcomeModal';
import TicketDetailsModal from '../../components/domain/TicketDetailsModal';
import { buildTicketColumns } from '../../components/domain/ticketColumns';
import { showOutcomeToast } from '../../components/domain/outcomeMessages';
import CertifyTicketForm from './CertifyTicketForm';
import { buildBiomedAssetColumns } from './maintenanceColumns';
import * as maintenanceService from '../../services/maintenanceService';
import * as readinessService from '../../services/readinessService';
import { useHospitals } from '../../hooks/useHospitals';
import { useToast } from '../../hooks/useToast';
import { BIOMED_LOCKED_STATUSES, OPEN_TICKET_STATUSES, READINESS_FILTERS, TICKET_STATUSES } from '../../constants/maintenance';
import { getStatusLabel } from '../../constants/statuses';
import { TOAST_TYPES } from '../../constants/uiSettings';
import { formatCurrency, formatDateTime, formatText } from '../../utils/format';
import { getLocationCode } from '../../utils/lookups';
import './MaintenanceQueuePage.css';

// Which assets the bottom table shows: only blocked ones (default) or every active unit.
const ASSET_SCOPE_OPTIONS = [
  { value: READINESS_FILTERS.BLOCKED, label: 'Blocked / Due Units Only' },
  { value: READINESS_FILTERS.ALL, label: 'All Active Units' },
];

function isOpenTicket(ticket) {
  return OPEN_TICKET_STATUSES.includes(ticket.status);
}

/**
 * Maintenance & Repair Queue ("/maintenance/queue"), ported from EquipCare_Updated/maintenance-team/maintenance-queue.*
 * Sections: open maintenance tickets (assign, certify), blocked / due assets (record an outcome) and the work-order log.
 * The prototype's "Run Auto-Scheduler" button is not here: preventive maintenance and expired-calibration tickets
 * are now created by a daily server job (inventory-service ASSET_SCHEDULE_CHECK), shown with the "Auto-Scheduler" source.
 */
function MaintenanceQueuePage() {
  const { showToast } = useToast();
  const { hospitalList } = useHospitals();

  const [ticketList, setTicketList] = useState([]);
  const [assetList, setAssetList] = useState([]);
  const [recordList, setRecordList] = useState([]);
  const [assetScope, setAssetScope] = useState(READINESS_FILTERS.BLOCKED);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  const [selectedTicket, setSelectedTicket] = useState(null);
  const [ticketToCertify, setTicketToCertify] = useState(null);
  const [assigningTicketId, setAssigningTicketId] = useState(null);
  const [assetToRecord, setAssetToRecord] = useState(null);
  const [selectedAssetId, setSelectedAssetId] = useState(null);

  useEffect(() => {
    loadQueue(assetScope);
  }, [assetScope]);

  async function loadQueue(scope) {
    try {
      setIsLoading(true);
      setLoadError('');
      const [tickets, assets, records] = await Promise.all([
        maintenanceService.getTickets(),
        readinessService.getReadinessAssets(scope),
        maintenanceService.getMaintenanceRecords(),
      ]);
      setTicketList(tickets);
      setAssetList(assets);
      setRecordList(records);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function reloadQueue() {
    loadQueue(assetScope);
  }

  async function handleAssign(ticket) {
    try {
      setAssigningTicketId(ticket.ticketId);
      const updatedTicket = await maintenanceService.assignTicket(ticket.ticketId);
      showToast(updatedTicket.ticketId + ' assigned to you (In Progress).');
      reloadQueue();
    } catch (error) {
      showToast(error.message, TOAST_TYPES.ERROR);
    } finally {
      setAssigningTicketId(null);
    }
  }

  function handleCertified(updatedTicket) {
    setTicketToCertify(null);
    showToast('Issued Maintenance Certificate ' + updatedTicket.certificateNo + ' for ' + updatedTicket.assetId + '.');
    reloadQueue();
  }

  function handleOutcomeSaved(savedRecord, recordType) {
    setAssetToRecord(null);
    showOutcomeToast(showToast, savedRecord, recordType);
    reloadQueue();
  }

  // Open tickets of one asset, offered in the maintenance form so the work can be linked to a ticket.
  function getOpenTicketsOfAsset(asset) {
    if (!asset) {
      return [];
    }
    return ticketList.filter((ticket) => ticket.assetId === asset.assetId && isOpenTicket(ticket));
  }

  function renderTicketActions(ticket) {
    const isAssigning = assigningTicketId === ticket.ticketId;
    return (
      <div className="table-actions maintenance-queue-actions">
        <button type="button" className="btn btn-secondary btn-xs" onClick={() => setSelectedTicket(ticket)}>View Details</button>
        {ticket.status === TICKET_STATUSES.OPEN && (
          <button type="button" className="btn btn-navy btn-xs" disabled={isAssigning} onClick={() => handleAssign(ticket)}>
            Assign to Me
          </button>
        )}
        {isOpenTicket(ticket) && (
          <button type="button" className="btn btn-primary btn-xs" onClick={() => setTicketToCertify(ticket)}>
            Certify &amp; Complete
          </button>
        )}
      </div>
    );
  }

  function renderAssetActions(asset) {
    const isLocked = BIOMED_LOCKED_STATUSES.includes(asset.operationalStatus);
    return (
      <div className="table-actions maintenance-queue-actions">
        <button type="button" className="btn btn-secondary btn-xs" onClick={() => setSelectedAssetId(asset.assetId)}>Details</button>
        {isLocked && <span className="small-text muted-text">Locked ({getStatusLabel(asset.operationalStatus)})</span>}
        {!isLocked && (
          <button type="button" className={asset.maintenanceBlocked ? 'btn btn-primary btn-xs' : 'btn btn-secondary btn-xs'}
            onClick={() => setAssetToRecord(asset)}>
            {asset.maintenanceBlocked ? 'Resolve / Clear' : 'Log Service'}
          </button>
        )}
      </div>
    );
  }

  const recordColumns = [
    { key: 'maintenanceId', label: 'Record ID', render: (record) => <strong className="mono">{record.maintenanceId}</strong> },
    { key: 'assetId', label: 'Asset ID', render: (record) => <span className="mono">{record.assetId}</span> },
    { key: 'equipmentName', label: 'Equipment', render: (record) => formatText(record.equipmentName) },
    { key: 'hospital', label: 'Hospital', render: (record) => <strong>{getLocationCode(hospitalList, record.hospitalId)}</strong> },
    { key: 'maintenanceType', label: 'Type', render: (record) => <StatusBadge status={record.maintenanceType} /> },
    { key: 'outcomeStatus', label: 'Outcome', render: (record) => <StatusBadge status={record.outcomeStatus} /> },
    { key: 'cost', label: 'Cost', render: (record) => formatCurrency(record.cost) },
    { key: 'technicianId', label: 'Technician', render: (record) => formatText(record.technicianId) },
    { key: 'ticketId', label: 'Ticket', render: (record) => <span className="mono small-text">{formatText(record.ticketId)}</span> },
    { key: 'performedAt', label: 'Performed', render: (record) => <span className="small-text">{formatDateTime(record.performedAt)}</span> },
  ];

  const openTicketList = ticketList.filter(isOpenTicket);

  function renderContent() {
    if (isLoading) {
      return <Loader text="Loading maintenance queue..." />;
    }
    if (loadError) {
      return <ErrorMessage message={loadError} onRetry={reloadQueue} />;
    }
    return (
      <>
        <div className="card">
          <div className="card-header">
            <div>
              <h2 className="card-title">Stakeholder Maintenance Tickets ({openTicketList.length} open)</h2>
              <p className="card-subtitle">Maintenance requests raised by Hospital Managers, renters and receipt checks</p>
            </div>
          </div>
          <DataTable columns={buildTicketColumns(hospitalList, renderTicketActions)} rows={openTicketList} rowKey="ticketId"
            emptyText="No open maintenance tickets." />
        </div>

        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Individual Unit Maintenance &amp; Clearance ({assetList.length})</h2>
            <select aria-label="Which units to show" className="maintenance-queue-scope" value={assetScope}
              onChange={(event) => setAssetScope(event.target.value)}>
              {ASSET_SCOPE_OPTIONS.map((option) => (
                <option key={option.value} value={option.value}>{option.label}</option>
              ))}
            </select>
          </div>
          <DataTable columns={buildBiomedAssetColumns(hospitalList, renderAssetActions)} rows={assetList} rowKey="assetId"
            emptyText="All units are safety cleared." />
        </div>

        <div className="card">
          <div className="card-header">
            <div>
              <h2 className="card-title">Biomedical Maintenance Work Orders ({recordList.length})</h2>
              <p className="card-subtitle">Preventive and corrective maintenance log across hospital branches</p>
            </div>
          </div>
          <DataTable columns={recordColumns} rows={recordList} rowKey="maintenanceId" emptyText="No maintenance work recorded yet." />
        </div>
      </>
    );
  }

  return (
    <>
      <div className="callout callout-teal">
        <span>
          <strong>Maintenance Certification:</strong> Completing a ticket issues a Maintenance Certificate and clears the
          asset&apos;s maintenance. Recording an outcome updates the asset&apos;s readiness in Central Inventory.
        </span>
      </div>

      <div className="callout callout-info">
        <span>
          <strong>Automatic scheduling:</strong> A daily server job opens tickets for preventive maintenance that is due and
          for expired calibrations. They appear in this queue with the source <strong>Auto-Scheduler</strong>.
        </span>
      </div>

      {renderContent()}

      <TicketDetailsModal ticket={selectedTicket} hospitalList={hospitalList} onClose={() => setSelectedTicket(null)} />

      {ticketToCertify && (
        <Modal title={'Biomedical Service & Certification — ' + ticketToCertify.ticketId} isOpen onClose={() => setTicketToCertify(null)}>
          <CertifyTicketForm ticket={ticketToCertify} hospitalList={hospitalList} onSaved={handleCertified}
            onCancel={() => setTicketToCertify(null)} />
        </Modal>
      )}

      <RecordOutcomeModal asset={assetToRecord} hospitalList={hospitalList} openTicketList={getOpenTicketsOfAsset(assetToRecord)}
        onClose={() => setAssetToRecord(null)} onSaved={handleOutcomeSaved} />

      <AssetDetailsDrawer assetId={selectedAssetId} hospitalList={hospitalList} onClose={() => setSelectedAssetId(null)}
        onUpdated={reloadQueue} />
    </>
  );
}

export default MaintenanceQueuePage;
