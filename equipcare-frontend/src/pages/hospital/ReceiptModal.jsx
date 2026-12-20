import Modal from '../../components/common/Modal';
import ReceiptForm from './ReceiptForm';

/**
 * The pop-up for "Confirm Receipt" or "Reject" of one delivered transfer.
 * Shared by Incoming Transfers and the Hospital Dashboard, so both behave the same.
 *
 * Usage:
 *   const [receiptAction, setReceiptAction] = useState(null);   // { transfer, accept } or null
 *   <ReceiptModal receiptAction={receiptAction} onClose={() => setReceiptAction(null)} onSaved={handleReceiptSaved} />
 *
 * Props:
 *   receiptAction -> { transfer, accept } (null = closed)
 *   onClose       -> called when the user closes the pop-up
 *   onSaved       -> called with (updatedTransfer, accept) after the server saved it
 */
function ReceiptModal({ receiptAction, onClose, onSaved }) {
  if (!receiptAction) {
    return null;
  }

  const { transfer, accept } = receiptAction;
  let title = 'Reject Delivery — ' + transfer.transferId;
  if (accept) {
    title = 'Confirm Receipt — ' + transfer.transferId;
  }

  return (
    <Modal title={title} isOpen onClose={onClose}>
      <ReceiptForm transfer={transfer} accept={accept} onSaved={onSaved} onCancel={onClose} />
    </Modal>
  );
}

export default ReceiptModal;
