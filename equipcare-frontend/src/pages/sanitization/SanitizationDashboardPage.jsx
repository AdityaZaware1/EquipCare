import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import DataTable from '../../components/common/DataTable';
import StatCard from '../../components/common/StatCard';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import SanitizationCertificateModal from '../../components/domain/SanitizationCertificateModal';
import { buildCertificateColumns, buildPendingAssetColumns, buildRequestColumns } from './sanitizationColumns';
import * as sanitizationService from '../../services/sanitizationService';
import { useHospitals } from '../../hooks/useHospitals';
import { SANITIZATION_PATHS } from '../../constants/menus';
import { DASHBOARD_RECENT_ROWS } from '../../constants/uiSettings';

/**
 * Cleaning & Sanitization Dashboard ("/sanitization/dashboard"), ported from EquipCare_Updated/sanitization-team/dashboard.html.
 * Numbers from GET /api/maintenance/dashboard/sanitization-summary, the open requests and pending assets from the queue,
 * and the most recent certificates.
 */
function SanitizationDashboardPage() {
  const navigate = useNavigate();
  const { hospitalList } = useHospitals();

  const [summary, setSummary] = useState(null);
  const [queue, setQueue] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [selectedCertificate, setSelectedCertificate] = useState(null);

  useEffect(() => {
    loadDashboard();
  }, []);

  async function loadDashboard() {
    try {
      setIsLoading(true);
      setLoadError('');
      const [sanitizationSummary, sanitizationQueue] = await Promise.all([
        sanitizationService.getSanitizationSummary(),
        sanitizationService.getSanitizationQueue(),
      ]);
      setSummary(sanitizationSummary);
      setQueue(sanitizationQueue);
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
    return <ErrorMessage message={loadError} onRetry={loadDashboard} />;
  }

  // On the dashboard every "work" button simply opens the queue page, where the work is done.
  const openQueueButton = () => (
    <Link className="btn btn-primary btn-xs" to={SANITIZATION_PATHS.QUEUE}>Open Queue</Link>
  );
  const viewCertificateButton = (certificate) => (
    <button type="button" className="btn btn-secondary btn-xs" onClick={() => setSelectedCertificate(certificate)}>
      View Certificate
    </button>
  );

  return (
    <>
      <div className="callout callout-teal">
        <span>
          <strong>Cleaner &amp; Bio-Sanitization Portal:</strong> Disinfect equipment after patient use or return. Once
          maintenance and sanitization pass, the equipment becomes Available again.
        </span>
        <Link className="btn btn-primary btn-sm" to={SANITIZATION_PATHS.QUEUE}>Open Sanitization Queue</Link>
      </div>

      <div className="kpi-grid">
        <StatCard label="Assets Pending Sanitization" value={summary.assetsPending} foot="Sanitization queue →" accent="amber"
          onClick={() => navigate(SANITIZATION_PATHS.QUEUE)} />
        <StatCard label="Open Requests" value={summary.pendingRequests} foot="Raised by hospitals →" accent="blue"
          onClick={() => navigate(SANITIZATION_PATHS.QUEUE)} />
        <StatCard label="Certificates This Month" value={summary.certificatesThisMonth} foot="Certificate registry →" accent="teal"
          onClick={() => navigate(SANITIZATION_PATHS.CERTIFICATES)} />
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Pending Sanitization Requests ({queue.openRequests.length})</h2>
          <Link className="btn btn-primary btn-xs" to={SANITIZATION_PATHS.QUEUE}>Process in Queue</Link>
        </div>
        <DataTable columns={buildRequestColumns(hospitalList, openQueueButton)} rows={queue.openRequests} rowKey="requestId"
          pageSize={DASHBOARD_RECENT_ROWS} emptyText="No open sanitization requests." />
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Equipment Awaiting Sanitization ({queue.assetsPending.length})</h2>
        </div>
        <DataTable columns={buildPendingAssetColumns(hospitalList, openQueueButton)} rows={queue.assetsPending} rowKey="assetId"
          pageSize={DASHBOARD_RECENT_ROWS} emptyText="No equipment currently awaiting sanitization." />
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Recent Sanitization Certificates</h2>
          <Link className="btn btn-secondary btn-xs" to={SANITIZATION_PATHS.CERTIFICATES}>View All</Link>
        </div>
        <DataTable columns={buildCertificateColumns(hospitalList, viewCertificateButton)} rows={summary.recentCertificates}
          rowKey="certificateNo" emptyText="No sanitization certificates issued yet." />
      </div>

      <SanitizationCertificateModal certificate={selectedCertificate} hospitalList={hospitalList}
        onClose={() => setSelectedCertificate(null)} />
    </>
  );
}

export default SanitizationDashboardPage;
