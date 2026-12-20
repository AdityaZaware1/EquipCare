import './ReportCharts.css';

const FULL_HEIGHT_PERCENT = 100;

// The tallest column is 100% high; the others are compared to it.
function findLargestValue(rows, seriesList) {
  let largestValue = 0;
  for (const row of rows) {
    for (const series of seriesList) {
      const value = Number(row[series.field]) || 0;
      if (value > largestValue) {
        largestValue = value;
      }
    }
  }
  return largestValue;
}

function getColumnHeight(value, largestValue) {
  if (largestValue === 0) {
    return 0;
  }
  return Math.round(((Number(value) || 0) / largestValue) * FULL_HEIGHT_PERCENT);
}

// Text shown when the mouse is over a column, for example "Jul · Deliveries: 4".
function buildColumnTitle(row, series) {
  const value = row[series.field];
  let valueText = String(value);
  if (series.formatValue) {
    valueText = series.formatValue(value);
  }
  return row.label + ' · ' + series.label + ': ' + valueText;
}

/**
 * Vertical CSS columns, one group per month (replaces the prototype's hard-coded "Monthly Deliveries Trend" bars).
 *
 * Usage:
 *   <ReportColumnChart rows={summary.monthlyTrend} rowKey="month" seriesList={LOGISTICS_TREND_SERIES} />
 *
 * Props:
 *   rows       -> list of objects with a "label" (shown under the group) and one number field per series
 *   rowKey     -> unique field of a row (for example "month")
 *   seriesList -> list of { field, label, fillClass, formatValue? }: one column per series in each group
 *   emptyText  -> text when the list is empty
 */
function ReportColumnChart({ rows, rowKey, seriesList, emptyText = 'No data yet.' }) {
  if (!rows || rows.length === 0) {
    return <div className="empty-state">{emptyText}</div>;
  }

  const largestValue = findLargestValue(rows, seriesList);

  return (
    <div>
      <div className="report-column-chart">
        {rows.map((row) => (
          <div key={row[rowKey]} className="report-column-group">
            <div className="report-column-bars">
              {seriesList.map((series) => (
                // Inline style is allowed here: the height comes from the data.
                <div key={series.field} className={'report-column ' + series.fillClass}
                  style={{ height: getColumnHeight(row[series.field], largestValue) + '%' }}
                  title={buildColumnTitle(row, series)}></div>
              ))}
            </div>
            <div className="report-column-label">{row.label}</div>
          </div>
        ))}
      </div>

      <div className="report-column-legend">
        {seriesList.map((series) => (
          <span key={series.field} className="report-column-legend-item">
            <span className={'report-column-swatch ' + series.fillClass}></span>
            {series.label}
          </span>
        ))}
      </div>
    </div>
  );
}

export default ReportColumnChart;
