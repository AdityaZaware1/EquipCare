import { useEffect, useState } from 'react';
import DataTable from '../../components/common/DataTable';
import StatCard from '../../components/common/StatCard';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import ReportBarRows from '../../components/charts/ReportBarRows';
import ReportColumnChart from '../../components/charts/ReportColumnChart';
import * as reportService from '../../services/reportService';
import { useToast } from '../../hooks/useToast';
import { HOSPITAL_CATALOG_CSV_FILE, HOSPITAL_CATALOG_CSV_HEADERS, REPORT_FILL_CLASSES } from '../../constants/reports';
import { TOAST_TYPES } from '../../constants/uiSettings';
import { RENTAL_CATEGORY_LABELS } from '../../constants/rental';
import { downloadCsvFile } from '../../utils/csvExport';
import { formatCurrency, formatText } from '../../utils/format';

// One column per month in "Monthly Rental Revenue" (field of the monthlyRevenue rows).
const REVENUE_SERIES = [
  { field: 'revenue', label: 'Rental Revenue', fillClass: REPORT_FILL_CLASSES.TEAL, formatValue: formatCurrency },
];

// One CSV line per catalog row from GET /api/rental/reports/hospital/catalog-rows (same order as HOSPITAL_CATALOG_CSV_HEADERS).
// The daily rate stays a plain number so Excel can add it up.
function buildCatalogCsvRow(row) {
  return [row.catalogItemId, row.assetId, row.name, row.category, row.manufacturer, row.statusLabel, row.location, row.dailyRate];
}

// The server sends the category code (MONITORING); show the readable name (Monitoring) next to each bar.
function addCategoryLabels(categoryRows) {
  const labelledRows = [];
  for (const row of categoryRows) {
    const categoryLabel = RENTAL_CATEGORY_LABELS[row.category] || row.category;
    labelledRows.push({ ...row, categoryLabel });
  }
  return labelledRows;
}

// "4.5" -> "4.5 days"; no value yet -> "—".
function formatDays(days) {
  if (days === null || days === undefined) {
    return '—';
  }
  return days + ' days';
}

/**
 * Branch Reports & Analytics ("/hospital/reports"), ported from EquipCare_Updated/hospital-manager/reports.html.
 * Every number comes from GET /api/rental/reports/hospital (the server always uses the manager's own hospital).
 * Added compared to the prototype: earned / open revenue, active rentals, average rental days, the monthly revenue
 * columns and the top equipment table. "Export Catalog CSV" downloads the rows of .../hospital/catalog-rows.
 */
function HospitalReportsPage() {
  const { showToast } = useToast();

  const [report, setReport] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [isExporting, setIsExporting] = useState(false);

  useEffect(() => {
    loadReport();
  }, []);

  async function loadReport() {
    try {
      setIsLoading(true);
      setLoadError('');
      const loadedReport = await reportService.getHospitalReport();
      setReport(loadedReport);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  async function handleExportCsv() {
    try {
      setIsExporting(true);
      const catalogRows = await reportService.getHospitalCatalogRows();
      downloadCsvFile(HOSPITAL_CATALOG_CSV_FILE, HOSPITAL_CATALOG_CSV_HEADERS, catalogRows.map(buildCatalogCsvRow));
      showToast('Exported ' + catalogRows.length + ' catalog items to ' + HOSPITAL_CATALOG_CSV_FILE + '.');
    } catch (error) {
      showToast(error.message, TOAST_TYPES.ERROR);
    } finally {
      setIsExporting(false);
    }
  }

  const topEquipmentColumns = [
    { key: 'name', label: 'Equipment', render: (item) => <strong>{item.name}</strong> },
    { key: 'catalogItemId', label: 'Catalog ID', render: (item) => <span className="mono">{item.catalogItemId}</span> },
    { key: 'rentals', label: 'Rentals' },
    { key: 'revenue', label: 'Revenue', render: (item) => formatCurrency(item.revenue) },
  ];

  if (isLoading && !report) {
    return <Loader text="Loading branch report..." />;
  }

  if (loadError) {
    return <ErrorMessage message={loadError} onRetry={loadReport} />;
  }

  return (
    <>
      <div className="callout callout-teal">
        <span>
          <strong>Inventory &amp; Rental Performance Summary — {formatText(report.hospitalName)}</strong> — Branch catalog
          utilization and external rental revenue.
        </span>
        <button type="button" className="btn btn-primary btn-sm" onClick={handleExportCsv} disabled={isExporting}>
          {isExporting ? 'Exporting...' : '↓ Export Catalog CSV'}
        </button>
      </div>

      <div className="kpi-grid">
        <StatCard label="Rental Revenue" value={formatCurrency(report.rentalRevenue)} foot="All approved rentals" accent="teal" />
        <StatCard label="Utilization Rate" value={report.utilizationRate + '%'} foot="Catalog items not available" accent="blue" />
        <StatCard label="Approved Requests" value={report.approvedRequests}
          foot={report.pendingRequests + ' pending · ' + report.rejectedRequests + ' rejected'} accent="green" />
        <StatCard label="Catalog Assets" value={report.catalogAssets} foot="In your rental catalog" accent="navy" />
      </div>

      <div className="kpi-grid">
        <StatCard label="Earned Revenue" value={formatCurrency(report.earnedRevenue)} foot="Returned rentals" accent="green" />
        <StatCard label="Open Revenue" value={formatCurrency(report.openRevenue)} foot="Rentals not returned yet" accent="amber" />
        <StatCard label="Active Rentals" value={report.activeRentals} foot={report.completedRentals + ' completed'} accent="blue" />
        <StatCard label="Avg Rental Days" value={formatDays(report.averageRentalDays)}
          foot={report.extensionsApproved + ' extensions · ' + report.recalls + ' recalls'} accent="slate" />
      </div>

      <div className="grid-2">
        <div className="card">
          <div className="card-header">
            <div>
              <h2 className="card-title">Status Breakdown</h2>
              <p className="card-subtitle">Catalog items by current status</p>
            </div>
          </div>
          <div className="card-body">
            <ReportBarRows rows={report.statusBreakdown} keyField="status" labelField="label" emptyText="No catalog items yet." />
          </div>
        </div>

        <div className="card">
          <div className="card-header">
            <div>
              <h2 className="card-title">Category Distribution</h2>
              <p className="card-subtitle">Catalog items by equipment category</p>
            </div>
          </div>
          <div className="card-body">
            <ReportBarRows rows={addCategoryLabels(report.categoryDistribution)} keyField="category" labelField="categoryLabel"
              fillClass={REPORT_FILL_CLASSES.BLUE} emptyText="No catalog items yet." />
          </div>
        </div>
      </div>

      <div className="grid-2">
        <div className="card">
          <div className="card-header">
            <div>
              <h2 className="card-title">Monthly Rental Revenue</h2>
              <p className="card-subtitle">
                Last {report.monthlyRevenue.length} months, by rental start date (point at a column to see the amount)
              </p>
            </div>
          </div>
          <div className="card-body">
            <ReportColumnChart rows={report.monthlyRevenue} rowKey="month" seriesList={REVENUE_SERIES}
              emptyText="No rentals in this period." />
          </div>
        </div>

        <div className="card">
          <div className="card-header">
            <div>
              <h2 className="card-title">Top Equipment by Revenue</h2>
              <p className="card-subtitle">The catalog items that earned the most</p>
            </div>
          </div>
          <DataTable columns={topEquipmentColumns} rows={report.topEquipment} rowKey="catalogItemId" emptyText="No rentals yet." />
        </div>
      </div>
    </>
  );
}

export default HospitalReportsPage;
