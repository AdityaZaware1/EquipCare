import { useEffect, useState } from 'react';
import ErrorMessage from '../common/ErrorMessage';
import Loader from '../common/Loader';
import DeliveryTracker from './DeliveryTracker';
import ResendOtpButton from './ResendOtpButton';
import * as deliveryService from '../../services/deliveryService';
import { JOB_TYPES } from '../../constants/logistics';
import './RentalDeliveryLegs.css';

// Heading of each leg.
const LEG_TITLES = {
  [JOB_TYPES.RENTAL_DELIVERY]: 'Delivery to the Renter',
  [JOB_TYPES.RETURN_PICKUP]: 'Return Pickup to the Hospital',
};

/**
 * The delivery legs of one rental (delivery to the renter and, later, the return pickup), each with a
 * <DeliveryTracker>. Loads GET /api/logistics/deliveries/by-rental/{rentalId} itself.
 * When the logged-in user is the RECEIVER of a leg that is not handed over yet, it explains where the OTP is
 * and shows "Resend OTP" (the OTP itself is only in the notification bell, never on the page).
 *
 * Props:
 *   rentalId        -> the rental
 *   receiverJobType -> the leg the logged-in user receives: JOB_TYPES.RENTAL_DELIVERY (renter) or
 *                      JOB_TYPES.RETURN_PICKUP (hospital manager)
 *   emptyText       -> optional text when no driver has been assigned yet
 */
function RentalDeliveryLegs({ rentalId, receiverJobType, emptyText = 'No delivery has been assigned yet. The Logistics Team will assign a driver.' }) {
  const [deliveryList, setDeliveryList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  useEffect(() => {
    loadDeliveries(rentalId);
  }, [rentalId]);

  async function loadDeliveries(idToLoad) {
    try {
      setIsLoading(true);
      setLoadError('');
      const deliveries = await deliveryService.getDeliveriesByRental(idToLoad);
      setDeliveryList(deliveries);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  if (isLoading) {
    return <Loader text="Loading delivery tracking..." />;
  }

  if (loadError) {
    return <ErrorMessage message={loadError} onRetry={() => loadDeliveries(rentalId)} />;
  }

  if (deliveryList.length === 0) {
    return <div className="empty-state">{emptyText}</div>;
  }

  return (
    <div className="rental-delivery-legs">
      {deliveryList.map((delivery) => {
        const isReceiverWaiting = delivery.jobType === receiverJobType && !delivery.otpVerifiedAt;
        return (
          <div key={delivery.deliveryId} className="rental-delivery-leg">
            <h4 className="rental-delivery-leg-title">{LEG_TITLES[delivery.jobType] || delivery.jobType}</h4>
            {isReceiverWaiting && (
              <div className="callout callout-teal">
                <span>
                  <strong>You are the receiver.</strong> Your 6-digit handover OTP is in the notification bell. Give it to the
                  driver only when the equipment is in front of you.
                </span>
                <ResendOtpButton deliveryId={delivery.deliveryId} />
              </div>
            )}
            <DeliveryTracker delivery={delivery} />
          </div>
        );
      })}
    </div>
  );
}

export default RentalDeliveryLegs;
