import Modal from '../../components/common/Modal';
import RaiseTicketForm from '../../components/domain/RaiseTicketForm';
import SanitizationRequestForm from '../../components/domain/SanitizationRequestForm';
import ExtendRentalForm from './ExtendRentalForm';
import ReturnRentalForm from './ReturnRentalForm';
import { RENTER_RENTAL_ACTIONS } from './renterRentalActions';
import { RENTER_SANITIZATION_REASON_OPTIONS } from '../../constants/rental';

// Window title for each action (prototype page titles).
const ACTION_TITLES = {
  [RENTER_RENTAL_ACTIONS.EXTEND]: 'Extend Rental Request',
  [RENTER_RENTAL_ACTIONS.RETURN]: 'Return Equipment Request',
  [RENTER_RENTAL_ACTIONS.MAINTENANCE]: 'Raise Maintenance Ticket',
  [RENTER_RENTAL_ACTIONS.SANITIZATION]: 'Raise Cleaning & Sanitization Request',
};

/**
 * The pop-up for one renter action on a rental (extend, return, maintenance ticket, sanitization request).
 * Shared by My Rental History and Rental Details.
 *
 * Usage:
 *   const [openAction, setOpenAction] = useState(null);   // { actionName, rental } or null
 *   <RentalActionModal openAction={openAction} onClose={() => setOpenAction(null)} onSaved={handleSaved} />
 *
 * Props:
 *   openAction -> { actionName, rental } (null = closed)
 *   onClose    -> called when the user closes the pop-up
 *   onSaved    -> called with (result, actionName, rental) after the server saved it
 */
function RentalActionModal({ openAction, onClose, onSaved }) {
  if (!openAction) {
    return null;
  }

  const { actionName, rental } = openAction;

  // The ticket and sanitization forms need the asset; a rental knows its asset id and name.
  const rentalAsset = { assetId: rental.assetId, equipmentName: rental.displayName, serialNumber: null };

  function handleSaved(result) {
    onSaved(result, actionName, rental);
  }

  function renderForm() {
    if (actionName === RENTER_RENTAL_ACTIONS.EXTEND) {
      return <ExtendRentalForm rental={rental} onSaved={handleSaved} onCancel={onClose} />;
    }
    if (actionName === RENTER_RENTAL_ACTIONS.RETURN) {
      return <ReturnRentalForm rental={rental} onSaved={handleSaved} onCancel={onClose} />;
    }
    if (actionName === RENTER_RENTAL_ACTIONS.MAINTENANCE) {
      return (
        <RaiseTicketForm asset={rentalAsset} locationName={rental.hospitalName} rentalId={rental.rentalId}
          onSaved={handleSaved} onCancel={onClose} />
      );
    }
    return (
      <SanitizationRequestForm asset={rentalAsset} locationName={rental.hospitalName} rentalId={rental.rentalId}
        reasonOptions={RENTER_SANITIZATION_REASON_OPTIONS} onSaved={handleSaved} onCancel={onClose} />
    );
  }

  return (
    <Modal title={ACTION_TITLES[actionName] + ' — ' + rental.contractNo} isOpen onClose={onClose}>
      {renderForm()}
    </Modal>
  );
}

export default RentalActionModal;
