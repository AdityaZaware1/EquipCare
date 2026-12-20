// Search helper for asset tables: does an asset match the text typed in a search box?

import { getLocationCode, getLocationName } from './lookups';

// True when the search text appears in the asset id, equipment name, serial number or hospital code/name.
// An empty search text matches every asset.
export function assetMatchesSearch(asset, searchText, hospitalList) {
  const cleanSearch = searchText.trim().toLowerCase();
  if (cleanSearch === '') {
    return true;
  }
  const searchableParts = [
    asset.assetId,
    asset.equipmentName,
    asset.serialNumber,
    getLocationCode(hospitalList, asset.currentHospitalId),
    getLocationName(hospitalList, asset.currentHospitalId),
  ];
  const searchableText = searchableParts.join(' ').toLowerCase();
  return searchableText.includes(cleanSearch);
}
