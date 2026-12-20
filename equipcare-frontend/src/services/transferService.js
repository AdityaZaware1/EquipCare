// Transfers = physical movement of allocated assets (inventory-service /api/inventory/transfers).
// Every action returns the updated TransferResponse (with its "timeline").

import api from './api';
import { API_PATHS } from '../constants/apiPaths';
import { removeEmptyValues } from '../utils/queryParams';

// filters (all optional) = { status, destinationHospitalId }.
// For a hospital manager the server only returns transfers coming to their own hospital.
export async function getTransfers(filters = {}) {
  const response = await api.get(API_PATHS.TRANSFERS, { params: removeEmptyValues(filters) });
  return response.data;
}

export async function getTransferById(transferId) {
  const response = await api.get(API_PATHS.TRANSFER_BY_ID(transferId));
  return response.data;
}

// pickup = { vehicleDetails, pickupDate }
export async function schedulePickup(transferId, pickup) {
  const response = await api.post(API_PATHS.TRANSFER_SCHEDULE_PICKUP(transferId), pickup);
  return response.data;
}

// dispatch = { vehicleDetails } (optional)
export async function dispatchTransfer(transferId, dispatch) {
  const response = await api.post(API_PATHS.TRANSFER_DISPATCH(transferId), dispatch);
  return response.data;
}

// delivery = { deliveryCondition: 'GOOD' | 'DAMAGED', transportCost }
export async function deliverTransfer(transferId, delivery) {
  const response = await api.post(API_PATHS.TRANSFER_DELIVER(transferId), delivery);
  return response.data;
}

// exception = { exceptionType: 'LOST' | 'DAMAGED' | 'DELAYED' | 'OTHER', reason }
export async function reportException(transferId, exception) {
  const response = await api.post(API_PATHS.TRANSFER_EXCEPTION(transferId), exception);
  return response.data;
}

// receipt = { accept: true | false, receivingCondition: 'GOOD' | 'DAMAGED', notes }
export async function confirmReceipt(transferId, receipt) {
  const response = await api.post(API_PATHS.TRANSFER_RECEIPT(transferId), receipt);
  return response.data;
}
