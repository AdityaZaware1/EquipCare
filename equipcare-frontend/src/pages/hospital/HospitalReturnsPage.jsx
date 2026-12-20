import { useEffect, useState } from 'react';
import ConfirmForm from '../../components/common/ConfirmForm';
import DataTable from '../../components/common/DataTable';
import FilterBar from '../../components/common/FilterBar';
import Modal from '../../components/common/Modal';
import StatCard from '../../components/common/StatCard';
import StatusBadge from '../../components/common/StatusBadge';
import Tabs from '../../components/common/Tabs';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import RentalDeliveryLegs from '../../components/domain/RentalDeliveryLegs';
import ReturnReceiptForm from './ReturnReceiptForm';
import * as assetService from '../../services/assetService';
import * as rentalService from '../../services/rentalService';
import * as returnService from '../../services/returnService';
import { useAuth } from '../../hooks/useAuth';
import { useHospitals } from '../../hooks/useHospitals';
import { useToast } from '../../hooks/useToast';
import { JOB_TYPES } from '../../constants/logistics';
import {
  FINISHED_RETURN_STATUSES,
  INCOMING_RETURN_STATUSES,
  IN_CHECKS_RETURN_STATUSES,
  RETURN_STATUSES,
} from '../../constants/rental';
import { formatDate, formatDateTime, formatText } from '../../utils/format';
import { findById, getLocationName } from '../../utils/lookups';

const TABS = {
  INCOMING: 'incoming',
  IN_CHECKS: 'in-checks',
  HISTORY: 'history',
  RECALLS: 'recalls',
};

const FILTER_FIELDS = [{ name: 'search', label: 'Search', type: 'search', placeholder: 'Search Return ID, Equipment or Customer...' }];

// Each return / recall with its rental attached (the rental has the equipment, renter and contract number).
function attachRentals(rowList, rentalList) {
  return rowList.map((row) => ({ ...row, rental: findById(rentalList, 'rentalId', row.rentalId) || {} }));
}

function rowMatchesSearch(row, idField, searchText) {
  const cleanSearch = searchText.trim().toLowerCase();
  if (cleanSearch === '') {
    return true;
  }
  const searchableText = [row[idField], row.rentalId, row.rental.contractNo, row.rental.displayName, row.rental.assetId, row.rental.renterName, row.rental.facilityName]
    .join(' ')
    .toLowerCase();
  return searchableText.includes(cleanSearch);
}

// Loads the assets of the returns in checks (one call each; few rows). A failing asset is simply left out.
async function loadAssetsById(returnRowList) {
  const assetsById = {};
  const assetIds = returnRowList.map((row) => row.rental.assetId).filter(Boolean);
  const results = await Promise.allSettled(assetIds.map((assetId) => assetService.getAssetById(assetId)));
  for (const result of results) {
    if (result.status === 'fulfilled') {
      assetsById[result.value.assetId] = result.value;
    } else {
      console.warn('Could not load an asset for the checks column:', result.reason.message);
    }
  }
  return assetsById;
}

// Shows a readiness value of the asset, or a dash when the asset could not be loaded.
function renderAssetStatus(asset, fieldName) {
  if (!asset || !asset[fieldName]) {
    return '—';
  }
  return <StatusBadge status={asset[fieldName]} />;
}

/**
 * Returns & Post-Return ("/hospital/returns"), ported from EquipCare_Updated/hospital-manager/returns.html.
 * Flow: customer return or recall → logistics return pickup (the hospital manager holds the OTP: "Resend OTP")
 * → the manager confirms receipt with the condition → maintenance and sanitization checks → the unit is available
 * again (automatically; "Complete Return" is the manual fallback). Also lists this hospital's recalls.
 */
function HospitalReturnsPage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const { hospitalList } = useHospitals();

  const [activeTab, setActiveTab] = useState(TABS.INCOMING);
  const [returnRowList, setReturnRowList] = useState([]);
  const [recallRowList, setRecallRowList] = useState([]);
  const [assetsById, setAssetsById] = useState({});
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [filterValues, setFilterValues] = useState({ search: '' });

  const [returnToReceive, setReturnToReceive] = useState(null);
  const [returnToComplete, setReturnToComplete] = useState(null);
  const [returnToTrack, setReturnToTrack] = useState(null);

  useEffect(() => {
    loadAll();
  }, []);

  async function loadAll() {
    try {
      setIsLoading(true);
      setLoadError('');
      const [returns, rentals, recalls] = await Promise.all([
        returnService.getReturns(),
        rentalService.getRentals(),
        returnService.getRecalls(),
      ]);
      const returnRows = attachRentals(returns, rentals);
      setReturnRowList(returnRows);
      setRecallRowList(attachRentals(recalls, rentals));
      const inChecksRows = returnRows.filter((row) => IN_CHECKS_RETURN_STATUSES.includes(row.status));
      setAssetsById(await loadAssetsById(inChecksRows));
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function handleReceived(updatedReturn) {
    setReturnToReceive(null);
    showToast('Return ' + updatedReturn.returnId + ' received! Sent to the Maintenance and Sanitization teams.');
    loadAll();
  }

  function handleCompleted(updatedReturn) {
    setReturnToComplete(null);
    showToast('Return ' + updatedReturn.returnId + ' completed; the unit is available in the rental catalog again.');
    loadAll();
  }

  function renderIncomingAction(row) {
    if (row.status === RETURN_STATUSES.DELIVERED_TO_HOSPITAL) {
      return (
        <button type="button" className="btn btn-primary btn-xs" onClick={() => setReturnToReceive(row)}>
          Confirm Receipt &rarr; Send to Maint &amp; Cleaner
        </button>
      );
    }
    if (row.status === RETURN_STATUSES.PICKUP_IN_TRANSIT) {
      return (
        <button type="button" className="btn btn-secondary btn-xs" onClick={() => setReturnToTrack(row)}>Track Pickup &amp; OTP</button>
      );
    }
    return <span className="pill pill-amber">Awaiting Logistics Pickup</span>;
  }

  function renderInChecksAction(row) {
    return (
      <div className="table-actions">
        <span className="small-text muted-text">Auto-available when both certify</span>
        <button type="button" className="btn btn-secondary btn-xs" onClick={() => setReturnToComplete(row)}>Complete Return</button>
      </div>
    );
  }

  const idColumn = { key: 'returnId', label: 'Return ID', render: (row) => <strong className="mono">{row.returnId}</strong> };
  const equipmentColumn = {
    key: 'equipment',
    label: 'Equipment',
    render: (row) => (
      <span>
        <strong>{formatText(row.rental.displayName)}</strong>
        <div className="mono small-text muted-text">{formatText(row.rental.assetId)}</div>
      </span>
    ),
  };
  const renterColumn = {
    key: 'renter',
    label: 'Renter / Customer',
    render: (row) => (
      <span>
        {formatText(row.rental.renterName)}
        <div className="small-text muted-text">{formatText(row.rental.facilityName)}</div>
      </span>
    ),
  };
  const statusColumn = { key: 'status', label: 'Return Status', render: (row) => <StatusBadge status={row.status} /> };

  const incomingColumns = [
    idColumn,
    { key: 'returnType', label: 'Type', render: (row) => <StatusBadge status={row.returnType} /> },
    equipmentColumn,
    renterColumn,
    { key: 'preferredDate', label: 'Pickup Date', render: (row) => formatDate(row.preferredDate) },
    statusColumn,
    { key: 'actions', label: 'Action', render: renderIncomingAction },
  ];

  const inChecksColumns = [
    idColumn,
    equipmentColumn,
    {
      key: 'received',
      label: 'Received',
      render: (row) => (
        <span>
          <StatusBadge status={row.receiptCondition} />
          <div className="small-text muted-text">{formatDateTime(row.receivedAt)}</div>
        </span>
      ),
    },
    { key: 'maintenance', label: 'Maintenance', render: (row) => renderAssetStatus(assetsById[row.rental.assetId], 'maintenanceStatus') },
    { key: 'sanitization', label: 'Sanitization', render: (row) => renderAssetStatus(assetsById[row.rental.assetId], 'sanitizationStatus') },
    { key: 'operational', label: 'Unit Status', render: (row) => renderAssetStatus(assetsById[row.rental.assetId], 'operationalStatus') },
    { key: 'actions', label: 'Action', render: renderInChecksAction },
  ];

  const historyColumns = [
    idColumn,
    { key: 'returnType', label: 'Type', render: (row) => <StatusBadge status={row.returnType} /> },
    equipmentColumn,
    renterColumn,
    { key: 'receiptCondition', label: 'Condition on Arrival', render: (row) => <StatusBadge status={row.receiptCondition} /> },
    { key: 'completedAt', label: 'Completed At', render: (row) => formatDateTime(row.completedAt) },
    statusColumn,
  ];

  const recallColumns = [
    { key: 'recallId', label: 'Recall ID', render: (row) => <strong className="mono">{row.recallId}</strong> },
    equipmentColumn,
    {
      key: 'facility',
      label: 'Target Facility',
      render: (row) => (
        <span>
          {formatText(row.rental.facilityName)}
          <div className="mono small-text muted-text">{formatText(row.rental.contractNo)}</div>
        </span>
      ),
    },
    { key: 'reason', label: 'Reason', render: (row) => <span className="small-text">{formatText(row.reason)}</span> },
    { key: 'urgency', label: 'Urgency', render: (row) => <StatusBadge status={row.urgency} /> },
    { key: 'recalledAt', label: 'Recalled At', render: (row) => formatDateTime(row.recalledAt) },
    { key: 'returnId', label: 'Return', render: (row) => <span className="mono small-text">{formatText(row.returnId)}</span> },
    { key: 'contractStatus', label: 'Contract Status', render: (row) => <StatusBadge status={row.rental.status} /> },
  ];

  const searchText = filterValues.search;
  const incomingRows = returnRowList.filter((row) => INCOMING_RETURN_STATUSES.includes(row.status) && rowMatchesSearch(row, 'returnId', searchText));
  const inChecksRows = returnRowList.filter((row) => IN_CHECKS_RETURN_STATUSES.includes(row.status) && rowMatchesSearch(row, 'returnId', searchText));
  const historyRows = returnRowList.filter((row) => FINISHED_RETURN_STATUSES.includes(row.status) && rowMatchesSearch(row, 'returnId', searchText));
  const recallRows = recallRowList.filter((row) => rowMatchesSearch(row, 'recallId', searchText));
  const toConfirmCount = returnRowList.filter((row) => row.status === RETURN_STATUSES.DELIVERED_TO_HOSPITAL).length;

  const tabList = [
    { key: TABS.INCOMING, label: 'Incoming & To Confirm (' + incomingRows.length + ')' },
    { key: TABS.IN_CHECKS, label: 'In Checks (' + inChecksRows.length + ')' },
    { key: TABS.HISTORY, label: 'History (' + historyRows.length + ')' },
    { key: TABS.RECALLS, label: 'Recalls (' + recallRows.length + ')' },
  ];

  function renderTable() {
    if (activeTab === TABS.INCOMING) {
      return <DataTable columns={incomingColumns} rows={incomingRows} rowKey="returnId" emptyText="No returns on the way to your hospital." />;
    }
    if (activeTab === TABS.IN_CHECKS) {
      return <DataTable columns={inChecksColumns} rows={inChecksRows} rowKey="returnId" emptyText="No returned units in checks." />;
    }
    if (activeTab === TABS.HISTORY) {
      return <DataTable columns={historyColumns} rows={historyRows} rowKey="returnId" emptyText="No completed returns yet." />;
    }
    return <DataTable columns={recallColumns} rows={recallRows} rowKey="recallId" emptyText="No recall requests recorded." />;
  }

  const hospitalName = getLocationName(hospitalList, user.hospitalId);

  return (
    <>
      <div className="callout callout-teal">
        <span>
          <strong>Return &amp; Post-Return Quality Flow ({hospitalName}):</strong>{' '}
          <em>
            Customer Return &rarr; Logistics Return Pickup to Hospital &rarr; Hospital Manager Confirms Receipt (Sends to Maintenance
            &amp; Cleaner) &rarr; Both Certify Clean &rarr; Automatically Available
          </em>.
        </span>
      </div>

      <div className="kpi-grid">
        <StatCard label="Incoming Returns" value={incomingRows.length} foot="Pickup on the way" accent="blue" onClick={() => setActiveTab(TABS.INCOMING)} />
        <StatCard label="Receipts to Confirm" value={toConfirmCount} foot="Delivered to your hospital" accent="amber"
          onClick={() => setActiveTab(TABS.INCOMING)} />
        <StatCard label="In Post-Return Checks" value={inChecksRows.length} foot="Maintenance & sanitization" accent="teal"
          onClick={() => setActiveTab(TABS.IN_CHECKS)} />
        <StatCard label="Recalls" value={recallRowList.length} foot="Hospital recalls" accent="red" onClick={() => setActiveTab(TABS.RECALLS)} />
      </div>

      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Return Requests &amp; Post-Return Inspection Queue</h2>
            <p className="card-subtitle">
              Confirm returned units arrived from Logistics to dispatch Maintenance &amp; Cleaner; once both pass, the unit automatically becomes Available
            </p>
          </div>
        </div>
        <Tabs tabList={tabList} activeKey={activeTab} onChange={setActiveTab} />
        <FilterBar fields={FILTER_FIELDS} values={filterValues} onChange={(fieldName, newValue) => setFilterValues({ [fieldName]: newValue })} />

        {isLoading && <Loader text="Loading returns..." />}
        {loadError && (
          <div className="card-body">
            <ErrorMessage message={loadError} onRetry={loadAll} />
          </div>
        )}
        {!isLoading && !loadError && renderTable()}
      </div>

      {returnToReceive && (
        <Modal title={'Confirm Return Receipt — ' + returnToReceive.returnId} isOpen onClose={() => setReturnToReceive(null)}>
          <ReturnReceiptForm returnRow={returnToReceive} onSaved={handleReceived} onCancel={() => setReturnToReceive(null)} />
        </Modal>
      )}

      {returnToComplete && (
        <Modal title={'Complete Return — ' + returnToComplete.returnId} isOpen onClose={() => setReturnToComplete(null)}>
          <ConfirmForm
            introText={'Manual fallback: finish return ' + returnToComplete.returnId + ' and make ' +
              formatText(returnToComplete.rental.displayName) + ' available in the rental catalog again. ' +
              'The server allows this only when maintenance and sanitization have cleared the unit.'}
            calloutClass="callout-info"
            confirmLabel="Complete Return"
            confirmClass="btn btn-primary"
            onConfirm={() => returnService.completeReturn(returnToComplete.returnId)}
            onSaved={handleCompleted}
            onCancel={() => setReturnToComplete(null)}
          />
        </Modal>
      )}

      {returnToTrack && (
        <Modal title={'Return Pickup Tracking — ' + returnToTrack.returnId} isOpen onClose={() => setReturnToTrack(null)}>
          <RentalDeliveryLegs rentalId={returnToTrack.rentalId} receiverJobType={JOB_TYPES.RETURN_PICKUP}
            emptyText="No driver has been assigned to this return pickup yet." />
        </Modal>
      )}
    </>
  );
}

export default HospitalReturnsPage;
