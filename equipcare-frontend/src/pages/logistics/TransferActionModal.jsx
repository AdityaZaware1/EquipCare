import Modal from '../../components/common/Modal';
import SchedulePickupForm from './SchedulePickupForm';
import DispatchForm from './DispatchForm';
import DeliverForm from './DeliverForm';
import TransferExceptionForm from './TransferExceptionForm';
import { LOGISTICS_ACTIONS } from './logisticsActions';

// Window title and form component for each logistics action.
const ACTION_SETTINGS = {
  [LOGISTICS_ACTIONS.SCHEDULE_PICKUP]: { title: 'Accept & Schedule Pickup', FormComponent: SchedulePickupForm },
  [LOGISTICS_ACTIONS.DISPATCH]: { title: 'Dispatch Transfer', FormComponent: DispatchForm },
  [LOGISTICS_ACTIONS.DELIVER]: { title: 'Mark Delivered', FormComponent: DeliverForm },
  [LOGISTICS_ACTIONS.EXCEPTION]: { title: 'Report Transfer Exception', FormComponent: TransferExceptionForm },
};

/**
 * The pop-up for one logistics action (schedule pickup, dispatch, deliver, exception).
 * Shared by the Logistics Dashboard, Transfer Orders and In-Transit pages.
 *
 * Usage:
 *   const [openAction, setOpenAction] = useState(null);   // { actionName, transfer } or null
 *   <TransferActionModal openAction={openAction} onClose={() => setOpenAction(null)} onSaved={handleSaved} />
 *
 * Props:
 *   openAction -> { actionName, transfer } (null = closed)
 *   onClose    -> called when the user closes the pop-up
 *   onSaved    -> called with (updatedTransfer, actionName) after the server saved it
 */
function TransferActionModal({ openAction, onClose, onSaved }) {
  if (!openAction) {
    return null;
  }

  const { actionName, transfer } = openAction;
  const { title, FormComponent } = ACTION_SETTINGS[actionName];

  return (
    <Modal title={title + ' — ' + transfer.transferId} isOpen onClose={onClose}>
      <FormComponent transfer={transfer} onSaved={(updatedTransfer) => onSaved(updatedTransfer, actionName)} onCancel={onClose} />
    </Modal>
  );
}

export default TransferActionModal;
