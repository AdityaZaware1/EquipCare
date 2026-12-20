// The four things a logistics user can do with a transfer, and when each button is shown.
// The server checks the same status rules again (docs/phase-3-api-contract.md "Transfers").

import { EXCEPTION_ALLOWED_STATUSES, TRANSFER_ORDER_STATUSES, TRANSFER_STATUSES } from '../../constants/sharing';

export const LOGISTICS_ACTIONS = {
  SCHEDULE_PICKUP: 'schedulePickup',
  DISPATCH: 'dispatch',
  DELIVER: 'deliver',
  EXCEPTION: 'exception',
};

// Returns the list of actions allowed for a transfer in its current status.
export function getAvailableActions(transfer) {
  const actionList = [];
  if (transfer.status === TRANSFER_STATUSES.PENDING_LOGISTICS) {
    actionList.push(LOGISTICS_ACTIONS.SCHEDULE_PICKUP);
  }
  if (TRANSFER_ORDER_STATUSES.includes(transfer.status)) {
    actionList.push(LOGISTICS_ACTIONS.DISPATCH);
  }
  if (transfer.status === TRANSFER_STATUSES.IN_TRANSIT) {
    actionList.push(LOGISTICS_ACTIONS.DELIVER);
  }
  if (EXCEPTION_ALLOWED_STATUSES.includes(transfer.status)) {
    actionList.push(LOGISTICS_ACTIONS.EXCEPTION);
  }
  return actionList;
}
