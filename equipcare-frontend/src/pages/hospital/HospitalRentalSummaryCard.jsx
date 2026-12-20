import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import StatCard from '../../components/common/StatCard';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import * as rentalDashboardService from '../../services/rentalDashboardService';
import { HOSPITAL_PATHS } from '../../constants/menus';

/**
 * "Branch External Rentals" numbers on the Hospital Dashboard (GET /api/rental/dashboard/hospital-summary).
 * Loads its own data, so the rest of the dashboard still works when rental-service is not running.
 */
function HospitalRentalSummaryCard() {
  const navigate = useNavigate();

  const [summary, setSummary] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  useEffect(() => {
    loadSummary();
  }, []);

  async function loadSummary() {
    try {
      setIsLoading(true);
      setLoadError('');
      const rentalSummary = await rentalDashboardService.getHospitalRentalSummary();
      setSummary(rentalSummary);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function renderBody() {
    if (isLoading) {
      return <Loader text="Loading rental numbers..." />;
    }
    if (loadError) {
      return <ErrorMessage message={loadError} onRetry={loadSummary} />;
    }
    return (
      <div className="kpi-grid">
        <StatCard label="Pending Rental Requests" value={summary.pendingRequests} foot="Approve or reject →" accent="amber"
          onClick={() => navigate(HOSPITAL_PATHS.RENTAL_REQUESTS)} />
        <StatCard label="Awaiting Dispatch" value={summary.awaitingDispatch} foot="Logistics to deliver" accent="blue" />
        <StatCard label="Active Rentals" value={summary.activeRentals} foot="With renters →" accent="green"
          onClick={() => navigate(HOSPITAL_PATHS.RENTAL_HISTORY)} />
        <StatCard label="Pending Extensions" value={summary.pendingExtensions} foot="Your decision →" accent="amber"
          onClick={() => navigate(HOSPITAL_PATHS.RENTAL_HISTORY)} />
        <StatCard label="Returns to Confirm" value={summary.returnsToConfirm} foot="Confirm receipt →" accent="red"
          onClick={() => navigate(HOSPITAL_PATHS.RETURNS)} />
        <StatCard label="Returns in Checks" value={summary.returnsInChecks} foot="Maintenance & sanitization →" accent="teal"
          onClick={() => navigate(HOSPITAL_PATHS.RETURNS)} />
      </div>
    );
  }

  return (
    <div className="card">
      <div className="card-header">
        <div>
          <h2 className="card-title">Branch External Rentals</h2>
          <p className="card-subtitle">Rental requests, active rentals, extensions and returns of your branch&apos;s equipment</p>
        </div>
      </div>
      <div className="card-body">{renderBody()}</div>
    </div>
  );
}

export default HospitalRentalSummaryCard;
