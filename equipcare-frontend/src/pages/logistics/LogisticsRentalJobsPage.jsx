import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import DataTable from '../../components/common/DataTable';
import FilterBar from '../../components/common/FilterBar';
import Modal from '../../components/common/Modal';
import StatCard from '../../components/common/StatCard';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import AssignJobForm from './AssignJobForm';
import RentalJobSummary from './RentalJobSummary';
import { buildRentalJobColumns } from './rentalJobColumns';
import * as logisticsJobService from '../../services/logisticsJobService';
import { useHospitals } from '../../hooks/useHospitals';
import { useToast } from '../../hooks/useToast';
import { LOGISTICS_PATHS } from '../../constants/menus';
import {
  ASSIGNABLE_JOB_STATUSES,
  DELIVERY_QUERY_PARAM,
  JOB_PRIORITY_OPTIONS,
  JOB_STATUSES,
  JOB_STATUS_OPTIONS,
  JOB_TYPES,
  JOB_TYPE_OPTIONS,
} from '../../constants/logistics';
import { buildPathWithQuery } from '../../utils/urls';
import './LogisticsRentalJobsPage.css';

const EMPTY_FILTERS = { search: '', type: '', status: '', priority: '' };

const FILTER_FIELDS = [
  { name: 'search', label: 'Search', type: 'search', placeholder: 'Job ID, rental, equipment or address...' },
  { name: 'type', label: 'Type', type: 'select', allLabel: 'All Types', options: JOB_TYPE_OPTIONS },
  { name: 'status', label: 'Status', type: 'select', allLabel: 'All Statuses', options: JOB_STATUS_OPTIONS },
  { name: 'priority', label: 'Priority', type: 'select', allLabel: 'All Priorities', options: JOB_PRIORITY_OPTIONS },
];

// Priority and search are applied in the browser (type and status are sent to the server).
function jobMatchesFilters(job, filterValues) {
  if (filterValues.priority && job.priority !== filterValues.priority) {
    return false;
  }
  const cleanSearch = filterValues.search.trim().toLowerCase();
  if (cleanSearch === '') {
    return true;
  }
  const searchableText = [job.jobId, job.rentalId, job.returnId, job.equipmentName, job.assetId, job.pickupAddress, job.dropAddress]
    .join(' ')
    .toLowerCase();
  return searchableText.includes(cleanSearch);
}

function countJobs(jobList, fieldName, value) {
  return jobList.filter((job) => job[fieldName] === value).length;
}

/**
 * Rental Deliveries & Pickups ("/logistics/rental-jobs"), ported from EquipCare_Updated/logistics-team/
 * scheduled-deliveries.html + view-request.html. The queue of rental deliveries (hospital → renter) and return
 * pickups (renter → hospital), separate from internal sharing transfers. "Assign Dispatch" picks a driver;
 * the server then sends the handover OTP to the receiver and the delivery appears on Active Dispatches & OTP.
 */
function LogisticsRentalJobsPage() {
  const navigate = useNavigate();
  const { showToast } = useToast();
  const { hospitalList } = useHospitals();

  const [jobList, setJobList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [filterValues, setFilterValues] = useState(EMPTY_FILTERS);

  const [jobToAssign, setJobToAssign] = useState(null);
  const [jobToView, setJobToView] = useState(null);

  useEffect(() => {
    loadJobs(filterValues.status, filterValues.type);
  }, [filterValues.status, filterValues.type]);

  async function loadJobs(status, type) {
    try {
      setIsLoading(true);
      setLoadError('');
      const jobs = await logisticsJobService.getJobs({ status, type });
      setJobList(jobs);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function handleFilterChange(fieldName, newValue) {
    setFilterValues({ ...filterValues, [fieldName]: newValue });
  }

  // After assigning, open the new delivery's tracking drawer (the prototype went to track-otp.html).
  function handleAssigned(delivery) {
    setJobToAssign(null);
    showToast('Assigned ' + delivery.driverName + '! Delivery ' + delivery.deliveryId + ' created; the receiver got the handover OTP.');
    navigate(buildPathWithQuery(LOGISTICS_PATHS.DELIVERIES, { [DELIVERY_QUERY_PARAM]: delivery.deliveryId }));
  }

  function renderActions(job) {
    if (ASSIGNABLE_JOB_STATUSES.includes(job.status)) {
      return (
        <button type="button" className="btn btn-primary btn-xs" onClick={() => setJobToAssign(job)}>Assign Dispatch</button>
      );
    }
    return (
      <button type="button" className="btn btn-secondary btn-xs" onClick={() => setJobToView(job)}>View Request</button>
    );
  }

  const filteredJobs = jobList.filter((job) => jobMatchesFilters(job, filterValues));

  return (
    <>
      <div className="kpi-grid">
        <StatCard label="Pending Assignment" value={countJobs(jobList, 'status', JOB_STATUSES.PENDING_ASSIGNMENT)}
          foot="Waiting for a driver" accent="amber" />
        <StatCard label="Assigned / On the Road" value={countJobs(jobList, 'status', JOB_STATUSES.ASSIGNED)}
          foot="Track on Active Dispatches" accent="teal" onClick={() => navigate(LOGISTICS_PATHS.DELIVERIES)} />
        <StatCard label="Rental Deliveries" value={countJobs(jobList, 'jobType', JOB_TYPES.RENTAL_DELIVERY)}
          foot="Hospital → renter" accent="blue" />
        <StatCard label="Return Pickups" value={countJobs(jobList, 'jobType', JOB_TYPES.RETURN_PICKUP)}
          foot="Renter → hospital" accent="navy" />
      </div>

      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Rental Deliveries &amp; Return Pickups Queue ({filteredJobs.length})</h2>
            <p className="card-subtitle">
              Separate field from inter-branch sharing transfers — review outbound rental dispatches and inbound customer return pickups
            </p>
          </div>
        </div>
        <FilterBar fields={FILTER_FIELDS} values={filterValues} onChange={handleFilterChange} />

        {isLoading && <Loader text="Loading rental logistics jobs..." />}
        {loadError && (
          <div className="card-body">
            <ErrorMessage message={loadError} onRetry={() => loadJobs(filterValues.status, filterValues.type)} />
          </div>
        )}
        {!isLoading && !loadError && (
          <DataTable columns={buildRentalJobColumns(renderActions)} rows={filteredJobs} rowKey="jobId"
            emptyText="No scheduled rental logistics requests found." />
        )}
      </div>

      {jobToAssign && (
        <Modal title={'Assign Delivery Personnel & Dispatch — ' + jobToAssign.jobId} isOpen onClose={() => setJobToAssign(null)}>
          <AssignJobForm job={jobToAssign} hospitalList={hospitalList} onSaved={handleAssigned} onCancel={() => setJobToAssign(null)} />
        </Modal>
      )}

      {jobToView && (
        <Modal title={'Rental Logistics Request — ' + jobToView.jobId} isOpen onClose={() => setJobToView(null)}>
          <RentalJobSummary job={jobToView} hospitalList={hospitalList} />
          {jobToView.delivery && (
            <div className="form-actions logistics-rental-jobs-view-actions">
              <button type="button" className="btn btn-primary"
                onClick={() => navigate(buildPathWithQuery(LOGISTICS_PATHS.DELIVERIES, { [DELIVERY_QUERY_PARAM]: jobToView.delivery.deliveryId }))}>
                Track &amp; OTP
              </button>
            </div>
          )}
        </Modal>
      )}
    </>
  );
}

export default LogisticsRentalJobsPage;
