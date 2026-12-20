import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import DataTable from '../../components/common/DataTable';
import FilterBar from '../../components/common/FilterBar';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import RentalActionButtons from './RentalActionButtons';
import RentalActionModal from './RentalActionModal';
import { buildRenterRentalColumns } from './renterRentalColumns';
import { getRentalActionMessage } from './renterRentalActions';
import * as rentalService from '../../services/rentalService';
import { useToast } from '../../hooks/useToast';
import { buildRentalPath } from '../../constants/menus';
import { RENTAL_STATUS_OPTIONS } from '../../constants/rental';
import { getStatusLabel } from '../../constants/statuses';
import './RenterRentalsPage.css';

const EMPTY_FILTERS = { search: '', status: '' };

const FILTER_FIELDS = [
  { name: 'search', label: 'Search', type: 'search', placeholder: 'Search Contract ID or Equipment...' },
  {
    name: 'status',
    label: 'Status',
    type: 'select',
    allLabel: 'All Statuses',
    options: RENTAL_STATUS_OPTIONS.map((status) => ({ value: status, label: getStatusLabel(status) })),
  },
];

function rentalMatchesSearch(rental, searchText) {
  const cleanSearch = searchText.trim().toLowerCase();
  if (cleanSearch === '') {
    return true;
  }
  const searchableText = [rental.contractNo, rental.rentalId, rental.displayName, rental.hospitalName].join(' ').toLowerCase();
  return searchableText.includes(cleanSearch);
}

/**
 * My Rental History ("/renter/rentals"), ported from EquipCare_Updated/external-renter/rental-history.html.
 * The renter's rental agreements (the server only returns their own). The Extend / Return / Maintenance / Sanitize
 * buttons follow the server's can* flags and the rental status; "View Details" opens the rental details page.
 */
function RenterRentalsPage() {
  const { showToast } = useToast();

  const [rentalList, setRentalList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [filterValues, setFilterValues] = useState(EMPTY_FILTERS);
  const [openAction, setOpenAction] = useState(null);

  // The status filter is sent to the server; the search text is applied in the browser.
  useEffect(() => {
    loadRentals(filterValues.status);
  }, [filterValues.status]);

  async function loadRentals(status) {
    try {
      setIsLoading(true);
      setLoadError('');
      const rentals = await rentalService.getRentals({ status });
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

  function handleActionSaved(result, actionName, rental) {
    setOpenAction(null);
    showToast(getRentalActionMessage(actionName, result, rental));
    loadRentals(filterValues.status);
  }

  function renderActions(rental) {
    return (
      <div className="table-actions renter-rentals-actions">
        <Link to={buildRentalPath(rental.rentalId)} className="btn btn-secondary btn-xs">View Details</Link>
        <RentalActionButtons rental={rental} onAction={(actionName) => setOpenAction({ actionName, rental })} />
      </div>
    );
  }

  const filteredRentals = rentalList.filter((rental) => rentalMatchesSearch(rental, filterValues.search));

  return (
    <>
      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">My Rental Agreements ({filteredRentals.length})</h2>
            <p className="card-subtitle">Manage active rentals, request extensions, initiate returns, or raise maintenance tickets</p>
          </div>
        </div>
        <FilterBar fields={FILTER_FIELDS} values={filterValues} onChange={handleFilterChange} />

        {isLoading && <Loader text="Loading your rentals..." />}
        {loadError && (
          <div className="card-body">
            <ErrorMessage message={loadError} onRetry={() => loadRentals(filterValues.status)} />
          </div>
        )}
        {!isLoading && !loadError && (
          <DataTable columns={buildRenterRentalColumns(renderActions)} rows={filteredRentals} rowKey="rentalId"
            emptyText="No rental agreements found." />
        )}
      </div>

      <RentalActionModal openAction={openAction} onClose={() => setOpenAction(null)} onSaved={handleActionSaved} />
    </>
  );
}

export default RenterRentalsPage;
