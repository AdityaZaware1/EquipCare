// Physical equipment units (inventory-service /api/inventory/assets).

import api from './api';
import { API_PATHS } from '../constants/apiPaths';
import { removeEmptyValues } from '../utils/queryParams';

// filters (all optional) = { hospitalId ('CENTRAL' = warehouse), categoryId, modelId, poolType,
//                            operationalStatus, condition, search }
export async function getAssets(filters = {}) {
  const response = await api.get(API_PATHS.ASSETS, { params: removeEmptyValues(filters) });
  return response.data;
}

export async function getAssetById(assetId) {
  const response = await api.get(API_PATHS.ASSET_BY_ID(assetId));
  return response.data;
}

// Newest event first.
export async function getAssetHistory(assetId) {
  const response = await api.get(API_PATHS.ASSET_HISTORY(assetId));
  return response.data;
}

// registration = RegisterAssetsRequest (see docs/phase-2-api-contract.md). Returns the list of new assets.
export async function registerBatch(registration) {
  const response = await api.post(API_PATHS.ASSETS_BATCH, registration);
  return response.data;
}

// changes = { locationLabel, condition, supplierName, invoiceReference, warrantyExpiryDate }
export async function updateAsset(assetId, changes) {
  const response = await api.put(API_PATHS.ASSET_BY_ID(assetId), changes);
  return response.data;
}

// reclassification = { poolType, designatedReserveHospitalId, reason }
export async function reclassifyAsset(assetId, reclassification) {
  const response = await api.post(API_PATHS.ASSET_RECLASSIFY(assetId), reclassification);
  return response.data;
}

export async function retireAsset(assetId, reason) {
  const response = await api.post(API_PATHS.ASSET_RETIRE(assetId), { reason });
  return response.data;
}

// usage = { action: 'START_USE' | 'RELEASE_AVAILABLE' | 'RELEASE_FOR_SANITIZATION', wardLocation, notes }
export async function setAssetUsage(assetId, usage) {
  const response = await api.post(API_PATHS.ASSET_USAGE(assetId), usage);
  return response.data;
}
