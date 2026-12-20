// The external renter's own cart (rental-service /api/rental/cart).

import api from './api';
import { API_PATHS } from '../constants/apiPaths';

// Returns the catalog items in the cart (CatalogItemResponse[]).
export async function getCart() {
  const response = await api.get(API_PATHS.CART);
  return response.data;
}

export async function addToCart(catalogItemId) {
  const response = await api.post(API_PATHS.CART, { catalogItemId });
  return response.data;
}

export async function removeFromCart(catalogItemId) {
  await api.delete(API_PATHS.CART_ITEM(catalogItemId));
}
