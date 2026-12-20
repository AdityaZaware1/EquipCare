import { useState } from 'react';
import * as deliveryService from '../../services/deliveryService';
import { useToast } from '../../hooks/useToast';
import { TOAST_TYPES } from '../../constants/uiSettings';
import { formatDateTime } from '../../utils/format';

/**
 * "Resend OTP" button for the RECEIVER of a delivery (the renter for a rental delivery, the hospital manager
 * for a return pickup). Calls POST /api/logistics/deliveries/{id}/resend-otp; the new OTP arrives in the
 * notification bell (it is never shown on the page). Also unlocks a delivery that had too many wrong tries.
 *
 * Props:
 *   deliveryId -> the delivery whose OTP should be sent again
 *   className  -> optional button classes (default: small secondary button)
 */
function ResendOtpButton({ deliveryId, className = 'btn btn-secondary btn-sm' }) {
  const { showToast } = useToast();
  const [isSending, setIsSending] = useState(false);

  async function handleClick() {
    try {
      setIsSending(true);
      const result = await deliveryService.resendOtp(deliveryId);
      showToast('A new OTP was sent at ' + formatDateTime(result.sentAt) + '. Open the notification bell to read it.');
    } catch (error) {
      showToast(error.message, TOAST_TYPES.ERROR);
    } finally {
      setIsSending(false);
    }
  }

  return (
    <button type="button" className={className} onClick={handleClick} disabled={isSending}>
      {isSending ? 'Sending...' : 'Resend OTP'}
    </button>
  );
}

export default ResendOtpButton;
