import { REPORT_FILL_CLASSES } from '../../constants/reports';
import './ReportCharts.css';

const MAX_PERCENT = 100;

// Keeps a percent between 0 and 100, so a wrong value can never break the layout.
function toSafePercent(percent) {
  const number = Number(percent) || 0;
  if (number < 0) {
    return 0;
  }
  if (number > MAX_PERCENT) {
    return MAX_PERCENT;
  }
  return number;
}

/**
 * Horizontal bars with "count (percent%)", for report breakdowns. The server sends count AND percent,
 * so the bar width is exactly the percent the server computed (not compared to the biggest bar like BarList).
 *
 * Usage:
 *   <ReportBarRows rows={summary.stageDistribution} keyField="stage" labelField="label" emptyText="No deliveries yet." />
 *
 * Props:
 *   rows       -> list of objects that have "count" and "percent"
 *   keyField   -> unique field of a row (for React's key)
 *   labelField -> field shown as the bar's name
 *   fillClass  -> colour class from REPORT_FILL_CLASSES (default teal)
 *   emptyText  -> text when the list is empty
 */
function ReportBarRows({ rows, keyField, labelField, fillClass = REPORT_FILL_CLASSES.TEAL, emptyText = 'No data yet.' }) {
  if (!rows || rows.length === 0) {
    return <div className="empty-state">{emptyText}</div>;
  }

  return (
    <div>
      {rows.map((row) => {
        const safePercent = toSafePercent(row.percent);
        return (
          <div key={row[keyField]} className="bar-row">
            <div className="bar-meta">
              <span>{row[labelField]}</span>
              <span>{row.count} ({safePercent}%)</span>
            </div>
            <div className="report-bar-track">
              {/* Inline style is allowed here: the width comes from the data. */}
              <div className={'report-bar-fill ' + fillClass} style={{ width: safePercent + '%' }}></div>
            </div>
          </div>
        );
      })}
    </div>
  );
}

export default ReportBarRows;
