import { useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import * as transferService from '../../services/transferService';
import { getTodayIsoDate } from '../../utils/format';
import { textOrNull } from '../../utils/formValues';
import { VEHICLE_DETAILS_MAX_LENGTH } from '../../constants/validationRules';
import { getInputClass, validateDateNotInPast } from '../../utils/validators';

/**
 * "Accept & Schedule Pickup" form. Calls POST /api/inventory/transfers/{id}/schedule-pickup
 * with { vehicleDetails, pickupDate }. The logged-in logistics user becomes the assigned employee
 * (the server takes it from the token). An empty vehicle uses the server's default vehicle.
 *
 * Props: transfer, onSaved(updatedTransfer), onCancel
 */
function SchedulePickupForm({ transfer, onSaved, onCancel }) {
  const [vehicleDetails, setVehicleDetails] = useState(transfer.vehicleDetails || '');
  const [pickupDate, setPickupDate] = useState(getTodayIsoDate());
  const [dateError, setDateError] = useState('');
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const pickupDateError = validateDateNotInPast(pickupDate, 'Pickup date');
    setDateError(pickupDateError);
    if (pickupDateError) {
      return;
    }

    try {
      setIsSaving(true);
      const updatedTransfer = await transferService.schedulePickup(transfer.transferId, {
        vehicleDetails: textOrNull(vehicleDetails),
        pickupDate,
      });
      onSaved(updatedTransfer);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="callout callout-teal">
        <span>
          Accept transfer order <strong>{transfer.transferId}</strong> ({transfer.assets.length} unit(s) of{' '}
          {transfer.equipmentName}) and schedule the pickup. It will be assigned to you.
        </span>
      </div>

      <FormField label="Vehicle Details" htmlFor="pickup-vehicle" hint="(empty = default vehicle)">
        <input id="pickup-vehicle" type="text" value={vehicleDetails} maxLength={VEHICLE_DETAILS_MAX_LENGTH} placeholder="e.g., Medical Van MH-12-AB-4521"
          onChange={(event) => setVehicleDetails(event.target.value)} />
      </FormField>

      <FormField label="Pickup Date" htmlFor="pickup-date" required error={dateError}>
        <input id="pickup-date" type="date" min={getTodayIsoDate()} value={pickupDate} className={getInputClass(dateError)}
          onChange={(event) => setPickupDate(event.target.value)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Cancel</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>Schedule Pickup</button>
      </div>
    </form>
  );
}

export default SchedulePickupForm;
