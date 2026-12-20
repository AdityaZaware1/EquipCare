// Toast text after the hospital manager confirmed or rejected a delivery.
// Shared by Incoming Transfers and the Hospital Dashboard.

import { TOAST_TYPES } from '../../constants/uiSettings';

export function showReceiptToast(showToast, updatedTransfer, accept) {
  if (accept) {
    showToast('Receipt confirmed for ' + updatedTransfer.transferId + '. Custody updated to your branch.');
    return;
  }
  showToast('Delivery ' + updatedTransfer.transferId + ' rejected. Units are quarantined for inspection.', TOAST_TYPES.WARN);
}
