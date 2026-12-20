// Rental catalog (rental-service /api/rental/catalog). See docs/phase-5-api-contract.md section 5 "Catalog".
// Every catalog item is a real RENTAL_POOL asset; readiness (bookable + reasons) comes from the server.

import api from './api';
import { API_PATHS } from '../constants/apiPaths';
import { removeEmptyValues } from '../utils/queryParams';

// filters (all optional) = { category, hospitalId, bookableOnly, search }.
// A renter only gets published items; a hospital manager gets all items of their own hospital
// plus the published items of other hospitals.
export async function getCatalog(filters = {}) {
  const response = await api.get(API_PATHS.CATALOG, { params: removeEmptyValues(filters) });
  return response.data;
}

export async function getCatalogItemById(catalogItemId) {
  const response = await api.get(API_PATHS.CATALOG_ITEM_BY_ID(catalogItemId));
  return response.data;
}

// Hospital manager: RENTAL_POOL assets of their hospital that are not listed yet (RentalAssetView[]).
export async function getPublishableAssets() {
  const response = await api.get(API_PATHS.CATALOG_PUBLISHABLE_ASSETS);
  return response.data;
}

// newItem = { assetId, rentalCategory, displayName, dailyRate, securityDeposit, minRentalDays,
//             deliveryAvailable, tag, description }
export async function createCatalogItem(newItem) {
  const response = await api.post(API_PATHS.CATALOG, newItem);
  return response.data;
}

// terms = the same fields as createCatalogItem, without assetId.
export async function updateCatalogItem(catalogItemId, terms) {
  const response = await api.put(API_PATHS.CATALOG_ITEM_BY_ID(catalogItemId), terms);
  return response.data;
}

export async function publishCatalogItem(catalogItemId) {
  const response = await api.post(API_PATHS.CATALOG_PUBLISH(catalogItemId));
  return response.data;
}

export async function unpublishCatalogItem(catalogItemId) {
  const response = await api.post(API_PATHS.CATALOG_UNPUBLISH(catalogItemId));
  return response.data;
}
