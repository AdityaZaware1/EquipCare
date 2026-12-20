// The actions a renter can start on one rental (buttons on My Rental History and Rental Details).
// Each opens a window in <RentalActionModal>; the toast after saving is built by getRentalActionMessage.

import { RENTER_CARE_RENTAL_STATUSES } from '../../constants/rental';

export const RENTER_RENTAL_ACTIONS = {
  EXTEND: 'EXTEND',
  RETURN: 'RETURN',
  MAINTENANCE: 'MAINTENANCE',
  SANITIZATION: 'SANITIZATION',
};

// Which action buttons to show. Extend / Return come from the server's can* flags; tickets and sanitization
// requests are allowed for an ACTIVE rental (docs/phase-6-api-contract.md section 6). The server checks again.
export function getAllowedRentalActions(rental) {
  const allowedActions = [];
  if (rental.canExtend) {
    allowedActions.push(RENTER_RENTAL_ACTIONS.EXTEND);
  }
  if (rental.canReturn) {
    allowedActions.push(RENTER_RENTAL_ACTIONS.RETURN);
  }
  if (RENTER_CARE_RENTAL_STATUSES.includes(rental.status)) {
    allowedActions.push(RENTER_RENTAL_ACTIONS.MAINTENANCE);
    allowedActions.push(RENTER_RENTAL_ACTIONS.SANITIZATION);
  }
  return allowedActions;
}

// Toast text after the server saved the action (prototype texts).
export function getRentalActionMessage(actionName, result, rental) {
  if (actionName === RENTER_RENTAL_ACTIONS.EXTEND) {
    return 'Extension ' + result.extensionId + ' sent to ' + rental.hospitalName + ' for approval.';
  }
  if (actionName === RENTER_RENTAL_ACTIONS.RETURN) {
    return 'Return ' + result.returnId + ' submitted! Logistics pickup scheduled back to ' + rental.hospitalName + '.';
  }
  if (actionName === RENTER_RENTAL_ACTIONS.MAINTENANCE) {
    return 'Maintenance ticket ' + result.ticketId + ' raised!';
  }
  return 'Sanitization request ' + result.requestId + ' sent to the Cleaning & Sanitization Team!';
}
