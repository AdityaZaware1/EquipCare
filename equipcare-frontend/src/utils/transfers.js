// Small text helpers for transfers and allocations, used by several tables.

import { getLocationCode } from './lookups';

// "CENTRAL → MCGH" (short hospital codes of the route).
export function formatRouteCodes(hospitalList, sourceHospitalId, destinationHospitalId) {
  return getLocationCode(hospitalList, sourceHospitalId) + ' → ' + getLocationCode(hospitalList, destinationHospitalId);
}

// "EQ-VNT-000001, EQ-VNT-000002" from a TransferResponse's assets list.
export function formatTransferAssetIds(transfer) {
  const assetIds = [];
  for (const asset of transfer.assets) {
    assetIds.push(asset.assetId);
  }
  return assetIds.join(', ');
}
