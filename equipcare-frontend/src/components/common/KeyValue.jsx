/**
 * One "label + value" box inside a .kv-grid (used in details drawers).
 *
 * Usage:
 *   <div className="kv-grid">
 *     <KeyValue label="Status"><StatusBadge status={transfer.status} /></KeyValue>
 *   </div>
 */
function KeyValue({ label, children }) {
  return (
    <div className="kv-item">
      <div className="kv-label">{label}</div>
      <div className="kv-val">{children}</div>
    </div>
  );
}

export default KeyValue;
