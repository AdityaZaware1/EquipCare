/**
 * A number card for dashboards, for example "Total Equipment: 120".
 *
 * Usage:
 *   <StatCard label="Total Equipment" value={120} foot="Across 4 hospitals" accent="teal" />
 *
 * Props:
 *   label   -> small grey title
 *   value   -> the big number
 *   foot    -> optional small text under the number
 *   accent  -> colour of the top border: teal, blue, green, amber, red, navy or slate
 *   onClick -> optional; if given, the card becomes clickable
 */
function StatCard({ label, value, foot, accent = 'teal', onClick }) {
  let className = 'kpi-card kpi-accent-' + accent;
  if (onClick) {
    className = className + ' clickable';
  }

  return (
    <div className={className} onClick={onClick}>
      <div className="kpi-label">{label}</div>
      <div className="kpi-value">{value}</div>
      {foot && <div className="kpi-foot">{foot}</div>}
    </div>
  );
}

export default StatCard;
