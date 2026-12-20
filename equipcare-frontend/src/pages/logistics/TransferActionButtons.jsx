import { LOGISTICS_ACTIONS, getAvailableActions } from './logisticsActions';

// Button text and colour for each action (texts from the prototype).
const BUTTON_SETTINGS = {
  [LOGISTICS_ACTIONS.SCHEDULE_PICKUP]: { label: 'Accept & Schedule', className: 'btn btn-secondary btn-xs' },
  [LOGISTICS_ACTIONS.DISPATCH]: { label: 'Dispatch', className: 'btn btn-primary btn-xs' },
  [LOGISTICS_ACTIONS.DELIVER]: { label: 'Mark Delivered', className: 'btn btn-primary btn-xs' },
  [LOGISTICS_ACTIONS.EXCEPTION]: { label: 'Report Exception', className: 'btn btn-danger btn-xs' },
};

/**
 * The action buttons of one transfer row on the logistics pages, plus "Track".
 * Only the actions allowed in the transfer's status are shown.
 *
 * Props:
 *   transfer -> the TransferResponse of the row
 *   onAction -> called with (actionName, transfer) when an action button is clicked
 *   onTrack  -> called with (transferId) when "Track" is clicked
 */
function TransferActionButtons({ transfer, onAction, onTrack }) {
  const actionList = getAvailableActions(transfer);

  return (
    <div className="table-actions">
      {actionList.map((actionName) => (
        <button key={actionName} type="button" className={BUTTON_SETTINGS[actionName].className}
          onClick={() => onAction(actionName, transfer)}>
          {BUTTON_SETTINGS[actionName].label}
        </button>
      ))}
      <button type="button" className="btn btn-secondary btn-xs" onClick={() => onTrack(transfer.transferId)}>
        Track
      </button>
    </div>
  );
}

export default TransferActionButtons;
