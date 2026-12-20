import { useEffect, useState } from 'react';
import Loader from '../../components/common/Loader';
import Modal from '../../components/common/Modal';
import SupportTicketForm from '../../components/domain/SupportTicketForm';
import * as deliveryService from '../../services/deliveryService';
import { DEFAULT_RENTER_SUPPORT_CATEGORY, RENTER_SUPPORT_PRIORITY_OPTIONS } from '../../constants/support';
import { getStatusLabel } from '../../constants/statuses';
import { formatText } from '../../utils/format';

// "Delivery DLV-000002 (In Transit)" for each leg of the rental (the delivery and, later, the return pickup).
function buildLegOptions(deliveryList) {
  return deliveryList.map((delivery) => ({
    value: delivery.deliveryId,
    label: getStatusLabel(delivery.jobType) + ' ' + delivery.deliveryId + ' (' + getStatusLabel(delivery.stage) + ')',
  }));
}

// The last leg in the list (the server lists the delivery first, then the return pickup) is picked at the start, because a problem is usually about the trip happening now.
function findNewestLegId(deliveryList) {
  if (deliveryList.length === 0) {
    return '';
  }
  return deliveryList[deliveryList.length - 1].deliveryId;
}

/**
 * "Report a delivery problem" window on the renter's Rental Details page (Phase 7).
 * Loads the delivery legs of the rental for the dropdown, then shows the shared SupportTicketForm
 * without the URGENT priority (renters may not choose it).
 *
 * Props:
 *   rental  -> the rental (null = closed)
 *   onSaved(createdTicket), onClose
 */
function ReportDeliveryProblemModal({ rental, onSaved, onClose }) {
  const [deliveryList, setDeliveryList] = useState([]);
  const [isLoadingLegs, setIsLoadingLegs] = useState(true);
  const [legsError, setLegsError] = useState('');

  const rentalId = rental ? rental.rentalId : null;

  useEffect(() => {
    if (!rentalId) {
      return;
    }
    loadLegs(rentalId);
  }, [rentalId]);

  // If the legs cannot be loaded, the problem can still be reported for the whole rental.
  async function loadLegs(idToLoad) {
    try {
      setIsLoadingLegs(true);
      setLegsError('');
      const deliveries = await deliveryService.getDeliveriesByRental(idToLoad);
      setDeliveryList(deliveries);
    } catch (error) {
      setLegsError(error.message);
    } finally {
      setIsLoadingLegs(false);
    }
  }

  if (!rental) {
    return null;
  }

  let introText = 'Tell the logistics team what went wrong with the delivery or pickup of ' + formatText(rental.displayName) +
    ' (' + rental.contractNo + '). You will see their answer in the Support Tickets list below.';
  if (legsError) {
    introText = introText + ' (The delivery list could not be loaded: ' + legsError + ')';
  }

  return (
    <Modal title={'Report a Delivery Problem — ' + rental.contractNo} isOpen onClose={onClose}>
      {!isLoadingLegs && (
        <SupportTicketForm
          introText={introText}
          deliveryOptions={buildLegOptions(deliveryList)}
          noDeliveryLabel="Not about a specific trip"
          defaultDeliveryId={findNewestLegId(deliveryList)}
          rentalId={rental.rentalId}
          priorityOptions={RENTER_SUPPORT_PRIORITY_OPTIONS}
          defaultCategory={DEFAULT_RENTER_SUPPORT_CATEGORY}
          submitLabel="Report Problem"
          onSaved={onSaved}
          onCancel={onClose}
        />
      )}
      {isLoadingLegs && <Loader text="Loading the deliveries of this rental..." />}
    </Modal>
  );
}

export default ReportDeliveryProblemModal;
