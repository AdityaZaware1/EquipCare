// Toast text after a logistics action was saved. Shared by the three logistics pages.

import { TOAST_TYPES } from '../../constants/uiSettings';
import { LOGISTICS_ACTIONS } from './logisticsActions';

const SUCCESS_TEXTS = {
  [LOGISTICS_ACTIONS.SCHEDULE_PICKUP]: ': pickup scheduled.',
  [LOGISTICS_ACTIONS.DISPATCH]: ': dispatched, now in transit.',
  [LOGISTICS_ACTIONS.DELIVER]: ': delivered. Waiting for hospital receipt.',
  [LOGISTICS_ACTIONS.EXCEPTION]: ': exception recorded.',
};

export function showLogisticsToast(showToast, updatedTransfer, actionName) {
  const message = updatedTransfer.transferId + SUCCESS_TEXTS[actionName];
  if (actionName === LOGISTICS_ACTIONS.EXCEPTION) {
    showToast(message, TOAST_TYPES.WARN);
    return;
  }
  showToast(message);
}
