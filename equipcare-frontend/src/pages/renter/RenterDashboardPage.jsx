import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import StatCard from '../../components/common/StatCard';
import DataTable from '../../components/common/DataTable';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import { buildRenterRequestColumns } from './renterRequestColumns';
import * as rentalDashboardService from '../../services/rentalDashboardService';
import { useAuth } from '../../hooks/useAuth';
import { RENTER_PATHS, buildRentalRequestPath } from '../../constants/menus';
import './RenterDashboardPage.css';

// The prototype shows numbers with 2 digits: 3 -> "03".
const KPI_DIGITS = 2;

function formatKpi(count) {
  return String(count).padStart(KPI_DIGITS, '0');
}

/**
 * Renter Dashboard ("/renter/dashboard"), ported from EquipCare_Updated/external-renter/dashboard.html.
 * The renter's own numbers (the server only counts their data), the latest requests and quick links.
 */
function RenterDashboardPage() {
  const navigate = useNavigate();
  const { user } = useAuth();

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
      const renterSummary = await rentalDashboardService.getRenterSummary();
      setSummary(renterSummary);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  if (isLoading) {
    return <Loader text="Loading dashboard..." />;
  }

  if (loadError) {
    return <ErrorMessage message={loadError} onRetry={loadSummary} />;
  }

  const recentColumns = buildRenterRequestColumns((request) => (
    <Link to={buildRentalRequestPath(request.requestId)} className="btn btn-secondary btn-xs">Details</Link>
  ));

  return (
    <>
      <div className="callout callout-teal">
        <span>
          <strong>Welcome, {user.fullName}</strong> • User ID: <span className="mono">{user.userId}</span>
        </span>
        <Link to={RENTER_PATHS.CATALOG} className="btn btn-primary btn-sm">Browse Equipment</Link>
      </div>

      <div className="kpi-grid">
        <StatCard label="My Active Rentals" value={formatKpi(summary.activeRentals)} foot="Dispatched or with you" accent="teal"
          onClick={() => navigate(RENTER_PATHS.RENTALS)} />
        <StatCard label="My Pending Requests" value={formatKpi(summary.pendingRequests)} foot="Waiting for the hospital's decision"
          accent="amber" onClick={() => navigate(RENTER_PATHS.REQUESTS)} />
        <StatCard label="Approved Requests" value={formatKpi(summary.approvedRequests)} foot="Awaiting dispatch or active" accent="green"
          onClick={() => navigate(RENTER_PATHS.REQUESTS)} />
        <StatCard label="My Saved Cart" value={formatKpi(summary.cartCount)} foot="Equipment saved by you" accent="blue"
          onClick={() => navigate(RENTER_PATHS.PROFILE)} />
        <StatCard label="Returns In Progress" value={formatKpi(summary.returnsInProgress)} foot="Pickup back to the hospital"
          accent="navy" onClick={() => navigate(RENTER_PATHS.RENTALS)} />
        <StatCard label="Pending Extensions" value={formatKpi(summary.pendingExtensions)} foot="Waiting for hospital approval"
          accent="slate" onClick={() => navigate(RENTER_PATHS.RENTALS)} />
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">My Recent Rental Requests</h2>
          <Link to={RENTER_PATHS.REQUESTS} className="btn btn-secondary btn-xs">View All</Link>
        </div>
        <DataTable columns={recentColumns} rows={summary.recentRequests} rowKey="requestId"
          emptyText="No rental requests yet. Click “Browse Equipment” to request your first medical device." />
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Quick Links</h2>
        </div>
        <div className="card-body renter-dashboard-links">
          <Link to={RENTER_PATHS.CATALOG} className="btn btn-secondary">Browse Rentable Equipment</Link>
          <Link to={RENTER_PATHS.REQUESTS} className="btn btn-secondary">My Rental Requests</Link>
          <Link to={RENTER_PATHS.RENTALS} className="btn btn-secondary">My Rental History</Link>
          <Link to={RENTER_PATHS.TICKETS} className="btn btn-secondary">Maintenance Tickets</Link>
          <Link to={RENTER_PATHS.PROFILE} className="btn btn-secondary">My Profile &amp; Cart</Link>
        </div>
      </div>
    </>
  );
}

export default RenterDashboardPage;
