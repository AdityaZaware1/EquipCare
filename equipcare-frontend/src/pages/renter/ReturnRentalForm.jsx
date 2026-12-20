import { useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import InfoField from '../../components/common/InfoField';
import StatusBadge from '../../components/common/StatusBadge';
import * as returnService from '../../services/returnService';
import { DEFAULT_RETURN_PICKUP_OFFSET_DAYS, RENTER_RETURN_TYPE_OPTIONS } from '../../constants/rental';
import { addDaysToToday, formatDate, getTodayIsoDate } from '../../utils/format';
import { getInputClass, hasNoErrors, validateDateNotInPast, validateRequired } from '../../utils/validators';
import { ADDRESS_MAX_LENGTH, NOTES_MAX_LENGTH } from '../../constants/validationRules';

const DATE_LABEL = 'Expected Pickup Date';
const REASON_LABEL = 'Reason For Return';
const ADDRESS_LABEL = 'Pickup Address';

function validateReturnForm(preferredDate, reason, pickupAddress) {
  return {
    preferredDate: validateDateNotInPast(preferredDate, DATE_LABEL),
    reason: validateRequired(reason, REASON_LABEL),
    pickupAddress: validateRequired(pickupAddress, ADDRESS_LABEL),
  };
}

/**
 * "Return Equipment Request" form (inside a Modal), ported from EquipCare_Updated/external-renter/return-request.html.
 * Calls POST /api/rental/rentals/{id}/return with { preferredDate, pickupAddress, reason }.
 * The server schedules a logistics return pickup back to the owning hospital and cancels a pending extension.
 * As in the prototype, the chosen return type is written in front of the reason ("[Early Return] ...").
 *
 * Props: rental (RentalResponse), onSaved(createdReturn), onCancel
 */
function ReturnRentalForm({ rental, onSaved, onCancel }) {
  const [returnType, setReturnType] = useState(RENTER_RETURN_TYPE_OPTIONS[0]);
  const [preferredDate, setPreferredDate] = useState(addDaysToToday(DEFAULT_RETURN_PICKUP_OFFSET_DAYS));
  const [pickupAddress, setPickupAddress] = useState(rental.deliveryAddress || '');
  const [reason, setReason] = useState('');
  const [formErrors, setFormErrors] = useState({});
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const errors = validateReturnForm(preferredDate, reason, pickupAddress);
    setFormErrors(errors);
    if (!hasNoErrors(errors)) {
      return;
    }

    try {
      setIsSaving(true);
      const createdReturn = await returnService.requestReturn(rental.rentalId, {
        preferredDate,
        pickupAddress: pickupAddress.trim(),
        reason: '[' + returnType + '] ' + reason.trim(),
      });
      onSaved(createdReturn);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setFormErrors(saveError.fieldErrors);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="grid-3">
        <InfoField label="Rental Contract ID"><span className="mono">{rental.contractNo}</span></InfoField>
        <InfoField label="Return Destination Hospital">{rental.hospitalName}</InfoField>
        <InfoField label="Current Rental Status"><StatusBadge status={rental.status} /></InfoField>
        <InfoField label="Equipment">{rental.displayName} <span className="mono small-text">({rental.assetId})</span></InfoField>
        <InfoField label="Rental Start Date">{formatDate(rental.startDate)}</InfoField>
        <InfoField label="Rental End Date">{formatDate(rental.endDate)}</InfoField>
      </div>

      <div className="grid-form-2">
        <FormField label="Return Type" htmlFor="return-type" required>
          <select id="return-type" value={returnType} onChange={(event) => setReturnType(event.target.value)}>
            {RENTER_RETURN_TYPE_OPTIONS.map((option) => (
              <option key={option} value={option}>{option}</option>
            ))}
          </select>
        </FormField>
        <FormField label={DATE_LABEL} htmlFor="return-date" required error={formErrors.preferredDate}>
          <input id="return-date" type="date" value={preferredDate} min={getTodayIsoDate()}
            onChange={(event) => setPreferredDate(event.target.value)} className={getInputClass(formErrors.preferredDate)} />
        </FormField>
      </div>

      <FormField label={ADDRESS_LABEL} htmlFor="return-address" required error={formErrors.pickupAddress}>
        <input id="return-address" type="text" value={pickupAddress} maxLength={ADDRESS_MAX_LENGTH} onChange={(event) => setPickupAddress(event.target.value)}
          className={getInputClass(formErrors.pickupAddress)} />
      </FormField>

      <FormField label={REASON_LABEL} htmlFor="return-reason" required error={formErrors.reason}>
        <textarea id="return-reason" maxLength={NOTES_MAX_LENGTH} rows="3" value={reason} placeholder="Specify reason for returning equipment..."
          onChange={(event) => setReason(event.target.value)} className={getInputClass(formErrors.reason)} />
      </FormField>

      <div className="callout callout-info">
        <span>
          A logistics return pickup back to <strong>{rental.hospitalName}</strong> is scheduled. The hospital manager receives
          the handover OTP for the return, so you do not need one. A pending extension request is cancelled.
        </span>
      </div>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Back</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>Schedule Logistics Return Pickup</button>
      </div>
    </form>
  );
}

export default ReturnRentalForm;
