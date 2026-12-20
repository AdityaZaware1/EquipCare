import { useEffect, useState } from 'react';
import Drawer from '../../components/common/Drawer';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import InfoField from '../../components/common/InfoField';
import Loader from '../../components/common/Loader';
import DeliveryTracker from '../../components/domain/DeliveryTracker';
import OtpVerifyForm from '../../components/domain/OtpVerifyForm';
import * as deliveryService from '../../services/deliveryService';
import { useToast } from '../../hooks/useToast';
import { DELIVERY_STAGES, JOB_TYPES, getNextManualStage } from '../../constants/logistics';
import { getStatusLabel } from '../../constants/statuses';
import { TOAST_TYPES } from '../../constants/uiSettings';
import { formatDateTime, formatText } from '../../utils/format';
import './DeliveryTrackingDrawer.css';
import { NOTES_MAX_LENGTH } from '../../constants/validationRules';

// Prototype heading: "Return Pickup to Hospital" or "Outbound Rental Delivery".
function getDirectionTitle(delivery) {
  if (delivery.jobType === JOB_TYPES.RETURN_PICKUP) {
    return 'Return Pickup to Hospital';
  }
  return 'Outbound Rental Delivery';
}

// Toast after a correct OTP (prototype texts).
function getVerifiedMessage(delivery) {
  if (delivery.jobType === JOB_TYPES.RETURN_PICKUP) {
    return 'Return OTP verified! ' + delivery.deliveryId + ' delivered back to the hospital, which will confirm the receipt.';
  }
  return 'Delivery OTP verified! ' + delivery.deliveryId + ' delivered and the rental is now Active.';
}

/**
 * The tracking panel of one rental delivery (slides in from the right), ported from logistics-team/track-otp.html:
 * delivery information, the read-only 5-step timeline, "Advance to next stage", driver notes and the OTP box.
 * Changes from the prototype: the steps are NOT clickable, the button stops at Reached Destination, and
 * Delivered is reached ONLY by verifying the OTP the driver gets from the receiver (no "Demo OTP", no "Mark complete").
 *
 * Props:
 *   deliveryId -> the delivery to show (null = closed)
 *   onClose    -> called when the drawer is closed
 *   onChanged  -> called after any change, so the page can reload its list
 */
function DeliveryTrackingDrawerContent({ deliveryId, onClose, onChanged }) {
  const { showToast } = useToast();

  const [delivery, setDelivery] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [notes, setNotes] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  useEffect(() => {
    if (!deliveryId) {
      return;
    }
    loadDelivery(deliveryId);
  }, [deliveryId]);

  async function loadDelivery(idToLoad) {
    try {
      setIsLoading(true);
      setLoadError('');
      const loadedDelivery = await deliveryService.getDeliveryById(idToLoad);
      showDelivery(loadedDelivery);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function showDelivery(updatedDelivery) {
    setDelivery(updatedDelivery);
    setNotes(updatedDelivery.notes || '');
  }

  // Runs one server call (advance / save notes), then shows the updated delivery and a toast.
  async function runAction(apiCall, successMessage) {
    try {
      setIsSaving(true);
      const updatedDelivery = await apiCall();
      showDelivery(updatedDelivery);
      showToast(successMessage(updatedDelivery));
      onChanged();
    } catch (error) {
      showToast(error.message, TOAST_TYPES.ERROR);
    } finally {
      setIsSaving(false);
    }
  }

  function handleAdvance(nextStage) {
    runAction(
      () => deliveryService.advanceStage(delivery.deliveryId, nextStage),
      (updatedDelivery) => 'Stage advanced to ' + getStatusLabel(updatedDelivery.stage) + '.',
    );
  }

  function handleSaveNotes() {
    runAction(() => deliveryService.saveNotes(delivery.deliveryId, notes.trim()), () => 'Driver notes saved.');
  }

  function handleVerified(updatedDelivery) {
    showDelivery(updatedDelivery);
    showToast(getVerifiedMessage(updatedDelivery));
    onChanged();
  }

  function renderAdvanceButton() {
    if (delivery.stage === DELIVERY_STAGES.DELIVERED) {
      return <span className="pill pill-teal">Handover complete</span>;
    }
    const nextStage = getNextManualStage(delivery.stage);
    if (!nextStage) {
      return <span className="small-text muted-text">Next step: OTP verification</span>;
    }
    return (
      <button type="button" className="btn btn-secondary btn-sm" disabled={isSaving} onClick={() => handleAdvance(nextStage)}>
        Advance to {getStatusLabel(nextStage)} →
      </button>
    );
  }

  function renderContent() {
    if (isLoading && !delivery) {
      return <Loader text="Loading delivery..." />;
    }
    if (loadError) {
      return <ErrorMessage message={loadError} onRetry={() => loadDelivery(deliveryId)} />;
    }
    if (!delivery) {
      return null;
    }

    return (
      <div className="delivery-drawer-content">
        <div className="card">
          <div className="card-header">
            <h3 className="card-title">Delivery Information ({getDirectionTitle(delivery)})</h3>
          </div>
          <div className="card-body grid-3">
            <InfoField label="Delivery / Job">
              <span className="mono">{delivery.deliveryId} / {delivery.jobId}</span>
            </InfoField>
            <InfoField label="Equipment">{formatText(delivery.equipmentName)}</InfoField>
            <InfoField label="Last Updated">{formatDateTime(delivery.updatedAt)}</InfoField>
          </div>
        </div>

        <div className="card">
          <div className="card-header">
            <h3 className="card-title">Delivery Timeline</h3>
            {renderAdvanceButton()}
          </div>
          <div className="card-body">
            <DeliveryTracker delivery={delivery} />
          </div>
        </div>

        <div className="card">
          <div className="card-body">
            <OtpVerifyForm delivery={delivery} onVerified={handleVerified} onFailed={() => loadDelivery(delivery.deliveryId)} />
          </div>
        </div>

        <div className="card">
          <div className="card-header">
            <h3 className="card-title">Delivery Notes</h3>
          </div>
          <div className="card-body form-stack">
            <FormField label="Driver Notes" htmlFor="delivery-drawer-notes">
              <textarea id="delivery-drawer-notes" maxLength={NOTES_MAX_LENGTH} rows="3" value={notes} onChange={(event) => setNotes(event.target.value)} />
            </FormField>
            <div>
              <button type="button" className="btn btn-secondary btn-sm" disabled={isSaving} onClick={handleSaveNotes}>
                Save Driver Notes
              </button>
            </div>
          </div>
        </div>
      </div>
    );
  }

  return (
    <Drawer isOpen={Boolean(deliveryId)} kicker="DELIVERY TRACKING & OTP VERIFICATION" title={formatText(deliveryId)} onClose={onClose}>
      {renderContent()}
    </Drawer>
  );
}

// key={deliveryId} starts a fresh drawer for every delivery, so an old delivery is never shown by mistake.
function DeliveryTrackingDrawer({ deliveryId, onClose, onChanged }) {
  return <DeliveryTrackingDrawerContent key={deliveryId} deliveryId={deliveryId} onClose={onClose} onChanged={onChanged} />;
}

export default DeliveryTrackingDrawer;
