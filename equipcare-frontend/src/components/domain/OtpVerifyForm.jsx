import { useState } from 'react';
import ErrorMessage from '../common/ErrorMessage';
import FormField from '../common/FormField';
import StatusBadge from '../common/StatusBadge';
import * as deliveryService from '../../services/deliveryService';
import { OTP_ENTRY_STAGE, OTP_LENGTH, OTP_MAX_ATTEMPTS, getOtpDisplayState } from '../../constants/logistics';
import { getStatusLabel } from '../../constants/statuses';
import { formatDateTime } from '../../utils/format';
import { getInputClass } from '../../utils/validators';
import './OtpVerifyForm.css';

// Everything that is not a digit (spaces or dashes in a pasted OTP).
const NON_DIGITS = /[^0-9]/g;

// Why the OTP box is closed right now ('' = the driver may type the OTP).
function getBlockedReason(delivery) {
  if (delivery.otpVerifiedAt) {
    return 'OTP verified on ' + formatDateTime(delivery.otpVerifiedAt) + '. The handover is complete.';
  }
  if (delivery.otpLocked) {
    return 'Too many wrong tries. The OTP is locked until the receiver asks for a new one ("Resend OTP").';
  }
  if (delivery.stage !== OTP_ENTRY_STAGE) {
    return 'Mark the delivery as ' + getStatusLabel(OTP_ENTRY_STAGE) + ' first, then enter the OTP.';
  }
  return '';
}

/**
 * The "OTP Verification" box of the logistics tracking drawer (prototype: track-otp.html).
 * The driver ASKS the receiver for the 6-digit OTP and types it here. The OTP is never shown to logistics:
 * the server sent it only to the receiver (the renter for a delivery, the hospital manager for a return pickup).
 * Calls POST /api/logistics/deliveries/{id}/verify-otp with { otp }. Wrong OTP -> the server's message is shown.
 *
 * Props:
 *   delivery   -> the DeliveryResponse
 *   onVerified -> called with the updated DeliveryResponse (stage DELIVERED)
 *   onFailed   -> called after a refused OTP, so the parent can reload the delivery (wrong-try count, lock)
 */
function OtpVerifyForm({ delivery, onVerified, onFailed }) {
  const [otp, setOtp] = useState('');
  const [otpError, setOtpError] = useState('');
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  const blockedReason = getBlockedReason(delivery);
  const isBlocked = blockedReason !== '';

  // Keep digits only, at most OTP_LENGTH of them (so "123 456" pasted from a message also works).
  function handleOtpChange(event) {
    const digitsOnly = event.target.value.replace(NON_DIGITS, '');
    setOtp(digitsOnly.slice(0, OTP_LENGTH));
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    if (otp.length !== OTP_LENGTH) {
      setOtpError('Enter all ' + OTP_LENGTH + ' digits of the OTP.');
      return;
    }
    setOtpError('');

    try {
      setIsSaving(true);
      const updatedDelivery = await deliveryService.verifyOtp(delivery.deliveryId, otp);
      setOtp('');
      onVerified(updatedDelivery);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setOtpError(saveError.fieldErrors.otp || '');
      onFailed();
    } finally {
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="otp-verify-header">
        <strong>OTP VERIFICATION</strong>
        <StatusBadge status={getOtpDisplayState(delivery)} />
      </div>

      <div className="callout callout-info">
        <span>
          <strong>Ask the receiver for the OTP.</strong> The 6-digit handover OTP was sent only to the receiver&apos;s
          EquipCare notifications. Logistics never sees it.
        </span>
      </div>

      {isBlocked && <div className="small-text muted-text">{blockedReason}</div>}

      <FormField label="Handover OTP" htmlFor="otp-verify-input" required error={otpError}
        hint={'(wrong tries: ' + (delivery.otpFailedAttempts || 0) + ' of ' + OTP_MAX_ATTEMPTS + ')'}>
        <div className="otp-verify-row">
          <input id="otp-verify-input" type="text" inputMode="numeric" autoComplete="one-time-code" value={otp}
            placeholder="_ _ _ _ _ _" disabled={isBlocked || isSaving} onChange={handleOtpChange}
            className={'otp-verify-input ' + getInputClass(otpError)} />
          <button type="submit" className="btn btn-primary" disabled={isBlocked || isSaving}>Verify OTP</button>
        </div>
      </FormField>

      <ErrorMessage message={errorMessage} />
    </form>
  );
}

export default OtpVerifyForm;
