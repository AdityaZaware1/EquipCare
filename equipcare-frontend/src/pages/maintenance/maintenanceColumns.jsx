// Table columns for asset lists on the maintenance pages (AssetResponse rows).

import StatusBadge from '../../components/common/StatusBadge';
import { getLocationCode } from '../../utils/lookups';

/**
 * Asset ID, Equipment, Serial, Location, Op Status, Maintenance, Calibration, Inspection, Action.
 * Shared by the Maintenance Dashboard and the Maintenance & Repair Queue.
 *
 * hospitalList  -> hospitals, to show the hospital code
 * renderActions -> function(asset) that returns the buttons of the last column
 */
export function buildBiomedAssetColumns(hospitalList, renderActions) {
  return [
    { key: 'assetId', label: 'Asset ID', render: (asset) => <strong className="mono">{asset.assetId}</strong> },
    { key: 'equipmentName', label: 'Equipment' },
    { key: 'serialNumber', label: 'Serial #', render: (asset) => <span className="mono small-text">{asset.serialNumber}</span> },
    { key: 'location', label: 'Location', render: (asset) => getLocationCode(hospitalList, asset.currentHospitalId) },
    { key: 'operationalStatus', label: 'Op Status', render: (asset) => <StatusBadge status={asset.operationalStatus} /> },
    { key: 'maintenanceStatus', label: 'Maint', render: (asset) => <StatusBadge status={asset.maintenanceStatus} /> },
    { key: 'calibrationStatus', label: 'Cal', render: (asset) => <StatusBadge status={asset.calibrationStatus} /> },
    { key: 'inspectionStatus', label: 'Insp', render: (asset) => <StatusBadge status={asset.inspectionStatus} /> },
    { key: 'actions', label: 'Action', render: renderActions },
  ];
}
