import InfoField from '../common/InfoField';
import StatusBadge from '../common/StatusBadge';
import TimelineStepper from '../common/TimelineStepper';
import { getOtpDisplayState } from '../../constants/logistics';
import { formatDateTime, formatPhone, formatText } from '../../utils/format';
import './DeliveryTracker.css';

// The API sends the timeline as [{ stage, label, done }]; <TimelineStepper> expects [{ step, label, done, at }].
function toStepperSteps(timeline) {
  const stepList = [];
  for (const timelineStep of timeline || []) {
    stepList.push({ step: timelineStep.stage, label: timelineStep.label, done: timelineStep.done, at: null });
  }
  return stepList;
}

// "Ravi Kumar (+91 98480 22222)" or just the name when there is no phone.
function formatDriver(delivery) {
  if (!delivery.driverPhone) {
    return formatText(delivery.driverName);
  }
  return formatText(delivery.driverName) + ' (' + formatPhone(delivery.driverPhone) + ')';
}

/**
 * Where a rental delivery is right now: the 5-step timeline (Packed → Shipped → In Transit → Reached Destination →
 * Delivered) plus the driver, vehicle and expected arrival. Ported from logistics-team/track-otp.html.
 * Read-only: the steps can NOT be clicked (DELIVERED is reached only by verifying the OTP).
 * Used by the logistics tracking drawer, the renter's rental details and the hospital returns page.
 *
 * Usage:
 *   <DeliveryTracker delivery={delivery} />
 *
 * Props:
 *   delivery -> a DeliveryResponse from logistics-service (it never contains the OTP)
 */
function DeliveryTracker({ delivery }) {
  return (
    <div className="delivery-tracker">
      <div className="delivery-tracker-header">
        <span className="mono small-text">{delivery.deliveryId}</span>
        <div className="delivery-tracker-badges">
          <StatusBadge status={delivery.jobType} />
          <StatusBadge status={delivery.stage} />
          <StatusBadge status={getOtpDisplayState(delivery)} />
        </div>
      </div>

      <TimelineStepper stepList={toStepperSteps(delivery.timeline)} />

      <div className="grid-3">
        <InfoField label="Delivery Personnel">{formatDriver(delivery)}</InfoField>
        <InfoField label="Vehicle"><span className="mono">{formatText(delivery.vehicleNumber)}</span></InfoField>
        <InfoField label="ETA (Expected Arrival)">{formatDateTime(delivery.expectedArrivalAt)}</InfoField>
        <InfoField label="Pickup From">{formatText(delivery.pickupAddress)}</InfoField>
        <InfoField label="Destination">{formatText(delivery.dropAddress)}</InfoField>
        <InfoField label="Dispatched / Delivered">
          {formatDateTime(delivery.dispatchedAt)} / {formatDateTime(delivery.deliveredAt)}
        </InfoField>
      </div>
    </div>
  );
}

export default DeliveryTracker;
