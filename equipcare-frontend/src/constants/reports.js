// Settings for the Phase 7 report pages (docs/phase-7-api-contract.md section 5).
// The numbers themselves are computed by the server; React only draws them and builds the CSV files.

// Months selector on Logistics Reports (the server accepts 1 to 12).
export const REPORT_MONTH_OPTIONS = [3, 6, 12];
export const DEFAULT_REPORT_MONTHS = 6;

// Colour classes for the CSS bars (defined in components/charts/ReportCharts.css).
export const REPORT_FILL_CLASSES = {
  TEAL: 'report-fill-teal',
  NAVY: 'report-fill-navy',
  BLUE: 'report-fill-blue',
  GREEN: 'report-fill-green',
  AMBER: 'report-fill-amber',
};

// The two columns of each month in the "Monthly Deliveries Trend" chart (field names of monthlyTrend rows).
export const LOGISTICS_TREND_SERIES = [
  { field: 'deliveries', label: 'Deliveries', fillClass: REPORT_FILL_CLASSES.TEAL },
  { field: 'returnPickups', label: 'Return Pickups', fillClass: REPORT_FILL_CLASSES.NAVY },
];

// ---------- CSV files ----------

export const LOGISTICS_DELIVERIES_CSV_FILE = 'equipcare-deliveries-report.csv';
export const HOSPITAL_CATALOG_CSV_FILE = 'equipcare-catalog-report.csv';

export const LOGISTICS_DELIVERIES_CSV_HEADERS = [
  'Delivery ID',
  'Job ID',
  'Job Type',
  'Equipment',
  'Driver',
  'Vehicle',
  'Stage',
  'OTP Verified',
  'Dispatched At',
  'Delivered At',
];

export const HOSPITAL_CATALOG_CSV_HEADERS = [
  'Catalog ID',
  'Asset ID',
  'Name',
  'Category',
  'Manufacturer',
  'Status',
  'Location',
  'Daily Rate',
];
