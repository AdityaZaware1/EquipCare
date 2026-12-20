import { useEffect, useState } from 'react';
import DataTable from '../../components/common/DataTable';
import FilterBar from '../../components/common/FilterBar';
import Modal from '../../components/common/Modal';
import StatCard from '../../components/common/StatCard';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import ExtensionDecisionForm from './ExtensionDecisionForm';
import HospitalRentalDrawer from './HospitalRentalDrawer';
import RecallForm from './RecallForm';
import * as rentalService from '../../services/rentalService';
import { useToast } from '../../hooks/useToast';
import { DECIDABLE_EXTENSION_STATUSES, EXTENSION_STATUSES, RENTAL_STATUSES, RENTAL_STATUS_OPTIONS } from '../../constants/rental';
import { getStatusLabel } from '../../constants/statuses';
import { formatCurrency, formatDate, formatText, getTodayIsoDate } from '../../utils/format';
import { formatRentalPeriod, isRentalDue } from '../../utils/rentals';

const EMPTY_FILTERS = { search: '', status: '' };

const FILTER_FIELDS = [
  { name: 'search', label: 'Search', type: 'search', placeholder: 'Search Contract ID, Equipment or Facility...' },
  {
    name: 'status',
    label: 'Status',
    type: 'select',
    allLabel: 'All Statuses',
    options: RENTAL_STATUS_OPTIONS.map((status) => ({ value: status, label: getStatusLabel(status) })),
  },
];

function rentalMatchesFilters(rental, filterValues) {
  if (filterValues.status && rental.status !== filterValues.status) {
    return false;
  }
  const cleanSearch = filterValues.search.trim().toLowerCase();
  if (cleanSearch === '') {
    return true;
  }
  const searchableText = [rental.contractNo, rental.rentalId, rental.displayName, rental.assetId, rental.facilityName, rental.renterName]
    .join(' ')
    .toLowerCase();
  return searchableText.includes(cleanSearch);
}

// Rentals whose latest extension request still waits for this hospital's decision.
function findRentalsWithPendingExtension(rentalList) {
  return rentalList.filter((rental) => rental.latestExtension && DECIDABLE_EXTENSION_STATUSES.includes(rental.latestExtension.status));
}

/**
 * Rental History & Recalls ("/hospital/rental-history"), ported from EquipCare_Updated/hospital-manager/rental-history.html.
 * Rentals of equipment owned by the manager's hospital (the server limits the list): pending extension requests
 * (approve / reject — new in Phase 6), the rental contracts with a details drawer (delivery legs, extensions)
 * and "Recall" for active rentals (shown when the server says canRecall). The recall list is on Returns.
 */
function HospitalRentalHistoryPage() {
  const { showToast } = useToast();

  const [rentalList, setRentalList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [filterValues, setFilterValues] = useState(EMPTY_FILTERS);

  const [extensionDecision, setExtensionDecision] = useState(null);
  const [rentalToRecall, setRentalToRecall] = useState(null);
  const [rentalToView, setRentalToView] = useState(null);

  useEffect(() => {
    loadRentals();
  }, []);

  async function loadRentals() {
    try {
      setIsLoading(true);
      setLoadError('');
      const rentals = await rentalService.getRentals();
      setRentalList(rentals);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function handleFilterChange(fieldName, newValue) {
    setFilterValues({ ...filterValues, [fieldName]: newValue });
  }

  function handleExtensionDecided(updatedExtension) {
    setExtensionDecision(null);
    if (updatedExtension.status === EXTENSION_STATUSES.APPROVED) {
      showToast('Extension ' + updatedExtension.extensionId + ' approved; the rental now ends on ' + formatDate(updatedExtension.requestedEndDate) + '.');
    } else {
      showToast('Extension ' + updatedExtension.extensionId + ' rejected; the renter has been notified.');
    }
    loadRentals();
  }

  function handleRecalled(createdRecall) {
    const contractNo = rentalToRecall.contractNo;
    setRentalToRecall(null);
    showToast('Recall ' + createdRecall.recallId + ' initiated! Logistics return pickup scheduled for ' + contractNo + '.');
    loadRentals();
  }

  function renderRentalActions(rental) {
    let recallLabel = 'Recall';
    if (isRentalDue(rental.endDate, getTodayIsoDate())) {
      recallLabel = 'Recall Overdue';
    }
    return (
      <div className="table-actions">
        <button type="button" className="btn btn-secondary btn-xs" onClick={() => setRentalToView(rental)}>Details</button>
        {rental.canRecall && (
          <button type="button" className="btn btn-danger btn-xs" onClick={() => setRentalToRecall(rental)}>{recallLabel}</button>
        )}
      </div>
    );
  }

  const rentalColumns = [
    {
      key: 'contractNo',
      label: 'Contract ID',
      render: (rental) => (
        <span>
          <strong className="mono">{rental.contractNo}</strong>
          <div className="small-text muted-text mono">{rental.rentalId}</div>
        </span>
      ),
    },
    {
      key: 'equipment',
      label: 'Equipment',
      render: (rental) => (
        <span>
          <strong>{rental.displayName}</strong>
          <div className="small-text muted-text mono">{rental.assetId}</div>
        </span>
      ),
    },
    {
      key: 'facility',
      label: 'Facility',
      render: (rental) => (
        <span>
          {formatText(rental.facilityName)}
          <div className="small-text muted-text">{formatText(rental.renterName)}</div>
        </span>
      ),
    },
    { key: 'period', label: 'Rental Period', render: (rental) => formatRentalPeriod(rental.startDate, rental.endDate) },
    { key: 'totalCost', label: 'Total Cost', render: (rental) => formatCurrency(rental.totalCost) },
    { key: 'status', label: 'Status', render: (rental) => <StatusBadge status={rental.status} /> },
    { key: 'actions', label: 'Actions', render: renderRentalActions },
  ];

  const extensionColumns = [
    { key: 'extensionId', label: 'Extension ID', render: (rental) => <strong className="mono">{rental.latestExtension.extensionId}</strong> },
    {
      key: 'contract',
      label: 'Contract / Equipment',
      render: (rental) => (
        <span>
          <span className="mono">{rental.contractNo}</span>
          <div className="small-text muted-text">{rental.displayName}</div>
        </span>
      ),
    },
    { key: 'facility', label: 'Facility', render: (rental) => formatText(rental.facilityName) },
    {
      key: 'dates',
      label: 'End Date (Old → New)',
      render: (rental) => formatDate(rental.latestExtension.previousEndDate) + ' → ' + formatDate(rental.latestExtension.requestedEndDate),
    },
    {
      key: 'added',
      label: 'Added',
      render: (rental) => rental.latestExtension.addedDays + ' Days · ' + formatCurrency(rental.latestExtension.addedCost),
    },
    { key: 'reason', label: 'Reason', render: (rental) => <span className="small-text">{formatText(rental.latestExtension.reason)}</span> },
    {
      key: 'actions',
      label: 'Actions',
      render: (rental) => (
        <div className="table-actions">
          <button type="button" className="btn btn-primary btn-xs"
            onClick={() => setExtensionDecision({ rental, extension: rental.latestExtension, approve: true })}>Approve</button>
          <button type="button" className="btn btn-danger btn-xs"
            onClick={() => setExtensionDecision({ rental, extension: rental.latestExtension, approve: false })}>Reject</button>
        </div>
      ),
    },
  ];

  const pendingExtensionRentals = findRentalsWithPendingExtension(rentalList);
  const filteredRentals = rentalList.filter((rental) => rentalMatchesFilters(rental, filterValues));
  const activeCount = rentalList.filter((rental) => rental.status === RENTAL_STATUSES.ACTIVE).length;

  let decisionTitle = '';
  if (extensionDecision) {
    decisionTitle = (extensionDecision.approve ? 'Approve' : 'Reject') + ' Extension — ' + extensionDecision.extension.extensionId;
  }

  if (isLoading && rentalList.length === 0) {
    return <Loader text="Loading rental history..." />;
  }

  if (loadError) {
    return <ErrorMessage message={loadError} onRetry={loadRentals} />;
  }

  return (
    <>
      <div className="kpi-grid">
        <StatCard label="Rental Contracts" value={rentalList.length} accent="navy" />
        <StatCard label="Active Rentals" value={activeCount} foot="With the renter" accent="green" />
        <StatCard label="Pending Extensions" value={pendingExtensionRentals.length} foot="Waiting for your decision" accent="amber" />
      </div>

      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Pending Extension Requests ({pendingExtensionRentals.length})</h2>
            <p className="card-subtitle">Renters asked to keep the equipment longer; the contract changes only after you approve</p>
          </div>
        </div>
        <DataTable columns={extensionColumns} rows={pendingExtensionRentals} rowKey="rentalId"
          emptyText="No extension requests waiting for a decision." />
      </div>

      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Rental Contracts &amp; Active Custody ({filteredRentals.length})</h2>
            <p className="card-subtitle">Inspect delivery legs and extensions, or recall rented equipment in an emergency</p>
          </div>
        </div>
        <FilterBar fields={FILTER_FIELDS} values={filterValues} onChange={handleFilterChange} />
        <DataTable columns={rentalColumns} rows={filteredRentals} rowKey="rentalId" emptyText="No rental history records found." />
      </div>

      {extensionDecision && (
        <Modal title={decisionTitle} isOpen onClose={() => setExtensionDecision(null)}>
          <ExtensionDecisionForm extension={extensionDecision.extension} rental={extensionDecision.rental}
            approve={extensionDecision.approve} onSaved={handleExtensionDecided} onCancel={() => setExtensionDecision(null)} />
        </Modal>
      )}

      {rentalToRecall && (
        <Modal title={'Recall Equipment — ' + rentalToRecall.displayName + ' (' + rentalToRecall.assetId + ')'} isOpen
          onClose={() => setRentalToRecall(null)}>
          <RecallForm rental={rentalToRecall} onSaved={handleRecalled} onCancel={() => setRentalToRecall(null)} />
        </Modal>
      )}

      <HospitalRentalDrawer rental={rentalToView} onClose={() => setRentalToView(null)} />
    </>
  );
}

export default HospitalRentalHistoryPage;
