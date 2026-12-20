import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import DataTable from '../../components/common/DataTable';
import StatCard from '../../components/common/StatCard';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import { buildRentalJobColumns } from './rentalJobColumns';
import * as logisticsDashboardService from '../../services/logisticsDashboardService';
import * as logisticsJobService from '../../services/logisticsJobService';
import * as personnelService from '../../services/personnelService';
import { LOGISTICS_PATHS } from '../../constants/menus';
import { JOB_STATUSES } from '../../constants/logistics';
import { DASHBOARD_RECENT_ROWS } from '../../constants/uiSettings';
import { formatPhone, formatText } from '../../utils/format';

const DRIVER_COLUMNS = [
  { key: 'personnelId', label: 'ID', render: (person) => <span className="mono">{person.personnelId}</span> },
  { key: 'fullName', label: 'Driver', render: (person) => <strong>{person.fullName}</strong> },
  { key: 'phone', label: 'Phone', render: (person) => formatPhone(person.phone) },
  {
    key: 'vehicle',
    label: 'Vehicle',
    render: (person) => (
      <span>
        <span className="mono">{formatText(person.vehicleNumber)}</span>
        <div className="small-text muted-text">{formatText(person.vehicleType)}</div>
      </span>
    ),
  },
  { key: 'status', label: 'Status', render: (person) => <StatusBadge status={person.status} /> },
  { key: 'currentJobId', label: 'Current Job', render: (person) => <span className="mono small-text">{formatText(person.currentJobId)}</span> },
];

/**
 * The external rental part of the Logistics Dashboard (prototype: logistics-team/dashboard.js):
 * rental-summary numbers, rental jobs waiting for a driver and the drivers' availability.
 * It loads its own data from logistics-service, so the internal sharing part of the dashboard still works
 * when logistics-service is not running.
 */
function LogisticsRentalOverview() {
  const navigate = useNavigate();

  const [summary, setSummary] = useState(null);
  const [pendingJobList, setPendingJobList] = useState([]);
  const [personnelList, setPersonnelList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  useEffect(() => {
    loadOverview();
  }, []);

  async function loadOverview() {
    try {
      setIsLoading(true);
      setLoadError('');
      const [rentalSummary, pendingJobs, people] = await Promise.all([
        logisticsDashboardService.getRentalLogisticsSummary(),
        logisticsJobService.getJobs({ status: JOB_STATUSES.PENDING_ASSIGNMENT }),
        personnelService.getPersonnel(),
      ]);
      setSummary(rentalSummary);
      setPendingJobList(pendingJobs);
      setPersonnelList(people);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  if (isLoading) {
    return <Loader text="Loading rental logistics..." />;
  }

  if (loadError) {
    return (
      <div className="card card-body">
        <ErrorMessage message={'Rental logistics could not be loaded: ' + loadError} onRetry={loadOverview} />
      </div>
    );
  }

  const jobColumns = buildRentalJobColumns(() => (
    <Link className="btn btn-primary btn-xs" to={LOGISTICS_PATHS.RENTAL_JOBS}>Assign Driver</Link>
  ));

  return (
    <>
      <div className="kpi-grid">
        <StatCard label="Pending Rental Logistics" value={summary.pendingJobs} foot="Deliveries & return pickups →" accent="blue"
          onClick={() => navigate(LOGISTICS_PATHS.RENTAL_JOBS)} />
        <StatCard label="Assigned Jobs" value={summary.assignedJobs} foot="Driver on the job" accent="navy"
          onClick={() => navigate(LOGISTICS_PATHS.RENTAL_JOBS)} />
        <StatCard label="Active Rental Dispatches" value={summary.activeDeliveries} foot="Verify OTP handover →" accent="green"
          onClick={() => navigate(LOGISTICS_PATHS.DELIVERIES)} />
        <StatCard label="Awaiting OTP" value={summary.awaitingOtp} foot="Reached destination →" accent="amber"
          onClick={() => navigate(LOGISTICS_PATHS.DELIVERIES)} />
        <StatCard label="Completed Today" value={summary.completedToday} foot="OTP-verified handovers" accent="teal" />
        <StatCard label="Available Drivers" value={summary.availableDrivers} foot={'Of ' + personnelList.length + ' delivery personnel'}
          accent="slate" />
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">External Rental Deliveries &amp; Return Pickups ({pendingJobList.length} Pending)</h2>
          <Link className="btn btn-primary btn-xs" to={LOGISTICS_PATHS.RENTAL_JOBS}>Open Rental Logistics</Link>
        </div>
        <DataTable columns={jobColumns} rows={pendingJobList} rowKey="jobId" pageSize={DASHBOARD_RECENT_ROWS}
          emptyText="No unassigned rental deliveries or return pickups." />
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Delivery Personnel Availability</h2>
        </div>
        <DataTable columns={DRIVER_COLUMNS} rows={personnelList} rowKey="personnelId" pageSize={DASHBOARD_RECENT_ROWS}
          emptyText="No delivery personnel registered." />
      </div>
    </>
  );
}

export default LogisticsRentalOverview;
