import { useEffect, useState } from 'react';
import DataTable from '../../components/common/DataTable';
import StatCard from '../../components/common/StatCard';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import ReportBarRows from '../../components/charts/ReportBarRows';
import ReportColumnChart from '../../components/charts/ReportColumnChart';
import * as reportService from '../../services/reportService';
import { useToast } from '../../hooks/useToast';
import {
  DEFAULT_REPORT_MONTHS,
  LOGISTICS_DELIVERIES_CSV_FILE,
  LOGISTICS_DELIVERIES_CSV_HEADERS,
  LOGISTICS_TREND_SERIES,
  REPORT_MONTH_OPTIONS,
} from '../../constants/reports';
import { TOAST_TYPES } from '../../constants/uiSettings';
import { downloadCsvFile } from '../../utils/csvExport';
import { formatDateTime, formatYesNo } from '../../utils/format';
import './LogisticsReportsPage.css';

// One CSV line per delivery row from GET /api/logistics/reports/deliveries (same order as LOGISTICS_DELIVERIES_CSV_HEADERS).
function buildDeliveryCsvRow(row) {
  return [
    row.deliveryId,
    row.jobId,
    row.jobTypeLabel,
    row.equipmentName,
    row.driverName,
    row.vehicleNumber,
    row.stageLabel,
    formatYesNo(row.otpVerified),
    formatDateTime(row.dispatchedAt),
    formatDateTime(row.deliveredAt),
  ];
}

// "12.5" -> "12.5 h"; no value yet -> "—".
function formatHours(hours) {
  if (hours === null || hours === undefined) {
    return '—';
  }
  return hours + ' h';
}

/**
 * Logistics Reports & Analytics ("/logistics/reports"), ported from EquipCare_Updated/logistics-team/reports.html.
 * Every number comes from GET /api/logistics/reports/summary?months=N (computed by the server). The prototype's
 * "Monthly Deliveries Trend" bars were hard-coded; here they are drawn from monthlyTrend.
 * "Export Deliveries CSV" downloads the rows from GET /api/logistics/reports/deliveries.
 */
function LogisticsReportsPage() {
  const { showToast } = useToast();

  const [months, setMonths] = useState(DEFAULT_REPORT_MONTHS);
  const [summary, setSummary] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [isExporting, setIsExporting] = useState(false);

  useEffect(() => {
    loadSummary(months);
  }, [months]);

  async function loadSummary(monthCount) {
    try {
      setIsLoading(true);
      setLoadError('');
      const loadedSummary = await reportService.getLogisticsReportSummary(monthCount);
      setSummary(loadedSummary);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  async function handleExportCsv() {
    try {
      setIsExporting(true);
      const deliveryRows = await reportService.getLogisticsDeliveryRows();
      downloadCsvFile(LOGISTICS_DELIVERIES_CSV_FILE, LOGISTICS_DELIVERIES_CSV_HEADERS, deliveryRows.map(buildDeliveryCsvRow));
      showToast('Exported ' + deliveryRows.length + ' deliveries to ' + LOGISTICS_DELIVERIES_CSV_FILE + '.');
    } catch (error) {
      showToast(error.message, TOAST_TYPES.ERROR);
    } finally {
      setIsExporting(false);
    }
  }

  const driverColumns = [
    { key: 'fullName', label: 'Driver', render: (driver) => <strong>{driver.fullName}</strong> },
    { key: 'personnelId', label: 'Personnel ID', render: (driver) => <span className="mono">{driver.personnelId}</span> },
    { key: 'completed', label: 'Completed Deliveries' },
    { key: 'active', label: 'Active Now' },
  ];

  function renderMonthSelector() {
    return (
      <div className="logistics-reports-months">
        <label htmlFor="logistics-reports-months">Period</label>
        <select id="logistics-reports-months" value={months} onChange={(event) => setMonths(Number(event.target.value))}>
          {REPORT_MONTH_OPTIONS.map((monthCount) => (
            <option key={monthCount} value={monthCount}>Last {monthCount} months</option>
          ))}
        </select>
      </div>
    );
  }

  function renderReport() {
    if (isLoading && !summary) {
      return <Loader text="Loading logistics report..." />;
    }
    if (loadError) {
      return <ErrorMessage message={loadError} onRetry={() => loadSummary(months)} />;
    }

    return (
      <>
        <div className="kpi-grid">
          <StatCard label="Completion Rate" value={summary.completionRate + '%'} foot="Delivered / all deliveries" accent="green" />
          <StatCard label="Active In-Transit" value={summary.activeInTransit} foot="Not delivered yet" accent="amber" />
          <StatCard label="Completed Handovers" value={summary.completedHandovers} foot="OTP verified" accent="blue" />
          <StatCard label="Pending Assignment" value={summary.pendingAssignment} foot="Jobs waiting for a driver" accent="red" />
        </div>

        <div className="kpi-grid">
          <StatCard label="Avg Delivery Time" value={formatHours(summary.averageDeliveryHours)} foot="Dispatched → delivered" accent="teal" />
          <StatCard label="OTP First-Try Success" value={summary.otpFirstTrySuccessRate + '%'} foot="Delivered with no wrong OTP" accent="navy" />
          <StatCard label="Open Support Tickets" value={summary.openSupportTickets} foot="Open or in progress" accent="slate" />
        </div>

        <div className="grid-2">
          <div className="card">
            <div className="card-header">
              <div>
                <h2 className="card-title">Monthly Deliveries Trend</h2>
                <p className="card-subtitle">Completed deliveries and return pickups per month (by delivered date)</p>
              </div>
            </div>
            <div className="card-body">
              <ReportColumnChart rows={summary.monthlyTrend} rowKey="month" seriesList={LOGISTICS_TREND_SERIES}
                emptyText="No deliveries in this period." />
            </div>
          </div>

          <div className="card">
            <div className="card-header">
              <div>
                <h2 className="card-title">Delivery Stage Distribution</h2>
                <p className="card-subtitle">Where every delivery is right now</p>
              </div>
            </div>
            <div className="card-body">
              <ReportBarRows rows={summary.stageDistribution} keyField="stage" labelField="label" emptyText="No deliveries yet." />
            </div>
          </div>
        </div>

        <div className="card">
          <div className="card-header">
            <div>
              <h2 className="card-title">Driver Performance ({summary.driverPerformance.length})</h2>
              <p className="card-subtitle">Completed and active deliveries per driver</p>
            </div>
          </div>
          <DataTable columns={driverColumns} rows={summary.driverPerformance} rowKey="personnelId" emptyText="No drivers registered." />
        </div>
      </>
    );
  }

  return (
    <>
      <div className="callout callout-teal">
        <span>
          <strong>Fleet Delivery Performance</strong> — Delivery turnaround, pending assignments and OTP verification
          metrics, computed from the logistics records.
        </span>
        <div className="logistics-reports-actions">
          {renderMonthSelector()}
          <button type="button" className="btn btn-primary btn-sm" onClick={handleExportCsv} disabled={isExporting}>
            {isExporting ? 'Exporting...' : '↓ Export Deliveries CSV'}
          </button>
        </div>
      </div>

      {renderReport()}
    </>
  );
}

export default LogisticsReportsPage;
