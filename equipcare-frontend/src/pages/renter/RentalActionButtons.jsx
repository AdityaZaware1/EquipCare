import { RENTER_RENTAL_ACTIONS, getAllowedRentalActions } from './renterRentalActions';

// Button text and colour for each action (prototype: rental-history.html).
const BUTTON_SETTINGS = {
  [RENTER_RENTAL_ACTIONS.EXTEND]: { label: 'Extend', className: 'btn btn-secondary' },
  [RENTER_RENTAL_ACTIONS.RETURN]: { label: 'Return', className: 'btn btn-secondary' },
  [RENTER_RENTAL_ACTIONS.MAINTENANCE]: { label: 'Maintenance', className: 'btn btn-primary' },
  [RENTER_RENTAL_ACTIONS.SANITIZATION]: { label: 'Sanitize', className: 'btn btn-secondary' },
};

/**
 * The Extend / Return / Maintenance / Sanitize buttons of one rental. Only the allowed ones are shown.
 *
 * Props:
 *   rental     -> a RentalResponse (with the server's canExtend / canReturn flags)
 *   onAction   -> called with the action name (RENTER_RENTAL_ACTIONS) when a button is clicked
 *   sizeClass  -> 'btn-xs' in tables (default) or 'btn-sm' on the details page
 */
function RentalActionButtons({ rental, onAction, sizeClass = 'btn-xs' }) {
  const allowedActions = getAllowedRentalActions(rental);
  if (allowedActions.length === 0) {
    return null;
  }

  return (
    <>
      {allowedActions.map((actionName) => (
        <button key={actionName} type="button" className={BUTTON_SETTINGS[actionName].className + ' ' + sizeClass}
          onClick={() => onAction(actionName)}>
          {BUTTON_SETTINGS[actionName].label}
        </button>
      ))}
    </>
  );
}

export default RentalActionButtons;
