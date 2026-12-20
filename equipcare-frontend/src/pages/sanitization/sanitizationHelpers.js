// Helpers shared by the sanitization pages.

import { getLocationName } from '../../utils/lookups';

// What the Sanitize window needs, built from a pending asset (AssetResponse).
export function buildTargetFromAsset(asset, hospitalList) {
  return {
    assetId: asset.assetId,
    equipmentName: asset.equipmentName,
    serialNumber: asset.serialNumber,
    locationName: getLocationName(hospitalList, asset.currentHospitalId),
    requestId: null,
  };
}

// What the Sanitize window needs, built from an open request (SanitizationRequestResponse).
export function buildTargetFromRequest(request, hospitalList) {
  return {
    assetId: request.assetId,
    equipmentName: request.equipmentName,
    serialNumber: request.serialNumber,
    locationName: getLocationName(hospitalList, request.hospitalId),
    requestId: request.requestId,
  };
}

// Toast text after a certificate was issued.
export function buildCertifiedMessage(certificate) {
  return 'Generated Certificate ' + certificate.certificateNo + ' for ' + certificate.assetId + ' — now Certified Clean.';
}
