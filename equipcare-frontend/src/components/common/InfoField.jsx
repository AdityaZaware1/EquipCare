/**
 * One grey "label + value" box (the prototype's .info-field), used on details pages.
 * Unlike KeyValue (which sits inside a .kv-grid), an InfoField can be placed in any grid (.grid-2, .grid-3).
 *
 * Usage:
 *   <div className="grid-3">
 *     <InfoField label="Security Deposit">₹25,000.00</InfoField>
 *   </div>
 */
function InfoField({ label, children }) {
  return (
    <div className="info-field">
      <div className="info-field-label">{label}</div>
      <div className="info-field-value">{children}</div>
    </div>
  );
}

export default InfoField;
