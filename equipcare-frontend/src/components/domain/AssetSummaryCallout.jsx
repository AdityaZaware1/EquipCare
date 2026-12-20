import { formatText } from '../../utils/format';

/**
 * A small blue box at the top of a work form that says which asset the form is about:
 * "ICU Mechanical Ventilator (SN-1001) · EQ-VNT-000001 · Location: Metro City General Hospital".
 * Used by the record-outcome, sanitize, ticket and sanitization-request forms.
 *
 * Props:
 *   assetId, equipmentName, serialNumber -> the asset (from an AssetResponse, ticket, request or rental;
 *                                           the serial number is left out when it is not known)
 *   locationName -> hospital name (optional)
 *   extraText    -> optional extra text at the end, for example "Ticket: MT-000001"
 */
function AssetSummaryCallout({ assetId, equipmentName, serialNumber, locationName, extraText }) {
  return (
    <div className="callout callout-info">
      <span>
        <strong>{formatText(equipmentName)}</strong>
        {serialNumber && <> ({serialNumber})</>} &middot; <span className="mono">{assetId}</span>
        {locationName && (
          <>
            {' '}&middot; Location: <strong>{locationName}</strong>
          </>
        )}
        {extraText && <> &middot; {extraText}</>}
      </span>
    </div>
  );
}

export default AssetSummaryCallout;
