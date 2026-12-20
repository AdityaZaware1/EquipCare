import StatusBadge from '../../components/common/StatusBadge';
import { CENTRAL_HOSPITAL_FILTER } from '../../constants/inventory';
import { formatDate } from '../../utils/format';
import { getLocationName } from '../../utils/lookups';

// A unique key for one source (the central warehouse has sourceHospitalId = null).
function getSourceKey(source) {
  return source.sourceHospitalId || CENTRAL_HOSPITAL_FILTER;
}

// How many of the selected assets belong to this source.
function countSelectedInSource(source, selectedAssetIds) {
  let count = 0;
  for (const asset of source.assets) {
    if (selectedAssetIds.includes(asset.assetId)) {
      count = count + 1;
    }
  }
  return count;
}

// "Central" for the warehouse, otherwise "12 km".
function formatDistance(source) {
  if (!source.sourceHospitalId) {
    return 'Central';
  }
  return source.distanceKm + ' km';
}

/**
 * Checkbox list of eligible assets, grouped by source (central warehouse first, then hospitals by distance).
 * Part of the Review & Match window on All Requests (port of the prototype's ".req-checklist").
 *
 * The picker stops the user from choosing
 *   - more units than the request still needs (remainingQuantity), and
 *   - more units from one source than it can give without breaking its reserve (safeMaxPick).
 * The server checks the same rules again when allocating.
 *
 * Props:
 *   stock            -> EligibleStockResponse from GET /requests/{id}/eligible-stock
 *   hospitalList     -> hospitals, to show names instead of IDs
 *   selectedAssetIds -> list of the asset IDs that are ticked
 *   onChange         -> called with the new list of ticked asset IDs
 */
function EligibleAssetPicker({ stock, hospitalList, selectedAssetIds, onChange }) {
  const isRequestFull = selectedAssetIds.length >= stock.remainingQuantity;

  function toggleAsset(assetId) {
    if (selectedAssetIds.includes(assetId)) {
      onChange(selectedAssetIds.filter((selectedId) => selectedId !== assetId));
    } else {
      onChange([...selectedAssetIds, assetId]);
    }
  }

  // A not-yet-ticked box is disabled when the request is full or this source reached its safe maximum.
  function isCheckboxDisabled(source, asset) {
    if (selectedAssetIds.includes(asset.assetId)) {
      return false;
    }
    if (isRequestFull) {
      return true;
    }
    return countSelectedInSource(source, selectedAssetIds) >= source.safeMaxPick;
  }

  const sourcesWithAssets = stock.sources.filter((source) => source.assets.length > 0);

  return (
    <div className="eligible-picker">
      {sourcesWithAssets.map((source) => (
        <div key={getSourceKey(source)} className="eligible-picker-source">
          <div className="eligible-picker-source-title">
            <span>
              {getLocationName(hospitalList, source.sourceHospitalId)} ({formatDistance(source)})
            </span>
            <span className="small-text muted-text">
              picked {countSelectedInSource(source, selectedAssetIds)} of max {source.safeMaxPick} safe
            </span>
          </div>
          {source.reserveNote && <div className="small-text muted-text">{source.reserveNote}</div>}

          {source.assets.map((asset) => (
            <label key={asset.assetId} className="eligible-picker-row">
              <span className="eligible-picker-row-main">
                <input type="checkbox" checked={selectedAssetIds.includes(asset.assetId)}
                  disabled={isCheckboxDisabled(source, asset)} onChange={() => toggleAsset(asset.assetId)} />
                <strong className="mono">{asset.assetId}</strong>
                <span className="small-text mono muted-text">{asset.serialNumber}</span>
              </span>
              <span className="small-text eligible-picker-row-meta">
                <StatusBadge status={asset.condition} /> Cal: {formatDate(asset.nextCalibrationDate)}
              </span>
            </label>
          ))}
        </div>
      ))}
    </div>
  );
}

export default EligibleAssetPicker;
