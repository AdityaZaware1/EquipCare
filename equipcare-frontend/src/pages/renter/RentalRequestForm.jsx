import { useEffect, useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import RentalCostPreview from './RentalCostPreview';
import * as rentalRequestService from '../../services/rentalRequestService';
import * as renterProfileService from '../../services/renterProfileService';
import { DEFAULT_RENTAL_DAYS, DEFAULT_START_OFFSET_DAYS, MAX_PENDING_REQUESTS_PER_RENTER } from '../../constants/rental';
import { addDaysToToday, getTodayIsoDate } from '../../utils/format';
import { textOrNull } from '../../utils/formValues';
import { getInputClass, hasNoErrors, validateRequired } from '../../utils/validators';
import { ADDRESS_MAX_LENGTH, NOTES_MAX_LENGTH, ORGANIZATION_NAME_MAX_LENGTH } from '../../constants/validationRules';

// Default period: start tomorrow, for 10 days (or longer when the minimum rental period is longer).
function buildEmptyForm(minRentalDays) {
  const numberOfDays = Math.max(DEFAULT_RENTAL_DAYS, minRentalDays);
  return {
    startDate: addDaysToToday(DEFAULT_START_OFFSET_DAYS),
    endDate: addDaysToToday(DEFAULT_START_OFFSET_DAYS + numberOfDays - 1),
    facilityName: '',
    deliveryAddress: '',
    notes: '',
  };
}

// "12 Lake Road" + "Hyderabad" -> "12 Lake Road, Hyderabad" (empty parts are left out).
function joinAddress(address, city) {
  const parts = [];
  if (address) {
    parts.push(address);
  }
  if (city) {
    parts.push(city);
  }
  return parts.join(', ');
}

// Simple form checks; the server checks the rental rules (bookable, minimum days, limits) again.
function validateForm(formValues, isDeliveryAvailable) {
  const errors = {};
  errors.startDate = validateRequired(formValues.startDate, 'Start date');
  if (!errors.startDate && formValues.startDate < getTodayIsoDate()) {
    errors.startDate = 'Start date cannot be in the past.';
  }
  errors.endDate = validateRequired(formValues.endDate, 'End date');
  if (!errors.endDate && formValues.startDate && formValues.endDate < formValues.startDate) {
    errors.endDate = 'End date cannot be before the start date.';
  }
  errors.facilityName = validateRequired(formValues.facilityName, 'Facility / clinic name');
  if (isDeliveryAvailable) {
    errors.deliveryAddress = validateRequired(formValues.deliveryAddress, 'Delivery address');
  }
  return errors;
}

/**
 * "Send Rental Request" form on the Equipment Details page, with the cost calculator.
 * Ported from the request modal of EquipCare_Updated/external-renter/equipment-details.html.
 * Calls POST /api/rental/requests. The facility and address are pre-filled from the renter's profile.
 *
 * Props:
 *   catalogItem -> the CatalogItemResponse being requested (must be bookable)
 *   onSaved     -> called with the new RentalRequestResponse
 */
function RentalRequestForm({ catalogItem, onSaved }) {
  const [formValues, setFormValues] = useState(buildEmptyForm(catalogItem.minRentalDays));
  const [formErrors, setFormErrors] = useState({});
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  // Pre-fill the facility and address from the profile. Not critical: if it fails the renter just types them.
  useEffect(() => {
    async function prefillFromProfile() {
      try {
        const profile = await renterProfileService.getMyProfile();
        setFormValues((currentValues) => ({
          ...currentValues,
          facilityName: currentValues.facilityName || profile.organizationName || profile.fullName || '',
          deliveryAddress: currentValues.deliveryAddress || joinAddress(profile.address, profile.city),
        }));
      } catch (error) {
        console.warn('Could not load the renter profile to pre-fill the form:', error.message);
      }
    }

    prefillFromProfile();
  }, []);

  function handleChange(event) {
    const { name, value } = event.target;
    setFormValues({ ...formValues, [name]: value });
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const errors = validateForm(formValues, catalogItem.deliveryAvailable);
    setFormErrors(errors);
    if (!hasNoErrors(errors)) {
      return;
    }

    try {
      setIsSaving(true);
      const savedRequest = await rentalRequestService.createRentalRequest({
        catalogItemId: catalogItem.catalogItemId,
        startDate: formValues.startDate,
        endDate: formValues.endDate,
        facilityName: formValues.facilityName.trim(),
        deliveryAddress: textOrNull(formValues.deliveryAddress),
        notes: textOrNull(formValues.notes),
      });
      onSaved(savedRequest);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setFormErrors(saveError.fieldErrors);
      setIsSaving(false);
    }
  }

  let addressHint = '(pickup only — optional)';
  if (catalogItem.deliveryAvailable) {
    addressHint = '';
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="grid-form-2">
        <FormField label="Owning Hospital (Approver)" htmlFor="rental-request-hospital">
          <input id="rental-request-hospital" type="text" value={catalogItem.hospitalName} readOnly />
        </FormField>

        <FormField label="Your Facility / Clinic Name" htmlFor="rental-request-facility" required error={formErrors.facilityName}>
          <input id="rental-request-facility" name="facilityName" type="text" value={formValues.facilityName} maxLength={ORGANIZATION_NAME_MAX_LENGTH}
            onChange={handleChange} className={getInputClass(formErrors.facilityName)} />
        </FormField>

        <FormField label="Rental Start Date" htmlFor="rental-request-start" required error={formErrors.startDate}>
          <input id="rental-request-start" name="startDate" type="date" min={getTodayIsoDate()} value={formValues.startDate}
            onChange={handleChange} className={getInputClass(formErrors.startDate)} />
        </FormField>

        <FormField label="Rental End Date" htmlFor="rental-request-end" required error={formErrors.endDate}>
          <input id="rental-request-end" name="endDate" type="date" min={formValues.startDate || getTodayIsoDate()}
            value={formValues.endDate} onChange={handleChange} className={getInputClass(formErrors.endDate)} />
        </FormField>
      </div>

      <RentalCostPreview startDate={formValues.startDate} endDate={formValues.endDate} catalogItem={catalogItem} />

      <FormField label="Delivery Address" htmlFor="rental-request-address" required={catalogItem.deliveryAvailable}
        hint={addressHint} error={formErrors.deliveryAddress}>
        <input id="rental-request-address" name="deliveryAddress" type="text" value={formValues.deliveryAddress} maxLength={ADDRESS_MAX_LENGTH}
          onChange={handleChange} className={getInputClass(formErrors.deliveryAddress)} />
      </FormField>

      <FormField label="Purpose of Rental / Notes" htmlFor="rental-request-notes" hint="(optional)" error={formErrors.notes}>
        <textarea id="rental-request-notes" maxLength={NOTES_MAX_LENGTH} name="notes" rows="3" value={formValues.notes}
          placeholder="Describe the clinical or operational need..." onChange={handleChange} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions rental-request-actions">
        <span className="small-text muted-text">
          Submitting reserves this device for you until the hospital decides. You can have at most {MAX_PENDING_REQUESTS_PER_RENTER} pending requests.
        </span>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>
          → Send Rental Request to Hospital
        </button>
      </div>
    </form>
  );
}

export default RentalRequestForm;
