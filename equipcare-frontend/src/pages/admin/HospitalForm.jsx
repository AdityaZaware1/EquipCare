import { useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import PhoneInput from '../../components/common/PhoneInput';
import * as hospitalService from '../../services/hospitalService';
import {
  ADDRESS_MAX_LENGTH,
  CITY_MAX_LENGTH,
  EMAIL_MAX_LENGTH,
  HOSPITAL_CODE_MAX_LENGTH,
  HOSPITAL_NAME_MAX_LENGTH,
  MIN_ADDRESS_LENGTH,
  MIN_NAME_LENGTH,
  PHONE_HINT,
  STATE_MAX_LENGTH,
} from '../../constants/validationRules';
import { cleanPhoneForEditing } from '../../utils/formValues';
import {
  validateRequired,
  validateRequiredText,
  validateEmail,
  validatePhone,
  hasNoErrors,
  getInputClass,
} from '../../utils/validators';

// Smallest allowed distance from the central warehouse (km).
const MIN_DISTANCE_KM = 0;

// Turns a hospital from the API into form values (all text, so inputs can show them).
function buildInitialValues(hospital) {
  if (!hospital) {
    return {
      hospitalName: '',
      hospitalCode: '',
      address: '',
      city: '',
      state: '',
      contactPhone: '',
      email: '',
      distanceFromCentralKm: '',
    };
  }
  let distanceText = '';
  if (hospital.distanceFromCentralKm !== null && hospital.distanceFromCentralKm !== undefined) {
    distanceText = String(hospital.distanceFromCentralKm);
  }
  return {
    hospitalName: hospital.hospitalName,
    hospitalCode: hospital.hospitalCode,
    address: hospital.address,
    city: hospital.city,
    state: hospital.state,
    // Old landline values like "+91-40-5550-0101" are cleaned to digits so the user can fix them.
    contactPhone: cleanPhoneForEditing(hospital.contactPhone),
    email: hospital.email,
    distanceFromCentralKm: distanceText,
  };
}

function validateHospitalForm(formValues) {
  let distanceError = '';
  const distanceText = formValues.distanceFromCentralKm.trim();
  const isDistanceGiven = distanceText !== '';
  if (isDistanceGiven && (!Number.isInteger(Number(distanceText)) || Number(distanceText) < MIN_DISTANCE_KM)) {
    distanceError = 'Distance must be a whole number of 0 or more.';
  }

  return {
    hospitalName: validateRequiredText(formValues.hospitalName, 'Hospital name', MIN_NAME_LENGTH),
    hospitalCode: validateRequired(formValues.hospitalCode, 'Hospital code'),
    address: validateRequiredText(formValues.address, 'Address', MIN_ADDRESS_LENGTH),
    city: validateRequired(formValues.city, 'City'),
    state: validateRequired(formValues.state, 'State'),
    contactPhone: validatePhone(formValues.contactPhone),
    email: validateEmail(formValues.email),
    distanceFromCentralKm: distanceError,
  };
}

// The JSON body for POST/PUT /api/org/hospitals. Empty distance = null (backend uses its default).
function buildHospitalRequest(formValues) {
  let distance = null;
  if (formValues.distanceFromCentralKm.trim() !== '') {
    distance = Number(formValues.distanceFromCentralKm);
  }
  return {
    hospitalName: formValues.hospitalName.trim(),
    hospitalCode: formValues.hospitalCode.trim().toUpperCase(),
    address: formValues.address.trim(),
    city: formValues.city.trim(),
    state: formValues.state.trim(),
    contactPhone: formValues.contactPhone.trim(),
    email: formValues.email.trim().toLowerCase(),
    distanceFromCentralKm: distance,
  };
}

/**
 * Create / edit form for a hospital branch (shown inside a Modal on the Hospitals page).
 *
 * Props:
 *   hospital -> the hospital to edit, or null to create a new one
 *   onSaved  -> called with the saved hospital after the API call succeeds
 *   onCancel -> called when the user clicks Cancel
 */
function HospitalForm({ hospital, onSaved, onCancel }) {
  const [formValues, setFormValues] = useState(buildInitialValues(hospital));
  const [formErrors, setFormErrors] = useState({});
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  const isEditMode = hospital !== null;

  function handleInputChange(event) {
    const { name, value } = event.target;
    setFormValues({ ...formValues, [name]: value });
    setFormErrors({ ...formErrors, [name]: '' });
  }

  function handlePhoneChange(digits) {
    setFormValues({ ...formValues, contactPhone: digits });
    setFormErrors({ ...formErrors, contactPhone: '' });
  }

  // Shows the phone / email error as soon as the user leaves the field.
  function handlePhoneBlur() {
    setFormErrors({ ...formErrors, contactPhone: validatePhone(formValues.contactPhone) });
  }

  function handleEmailBlur() {
    setFormErrors({ ...formErrors, email: validateEmail(formValues.email) });
  }

  async function saveHospital(hospitalRequest) {
    if (isEditMode) {
      return hospitalService.updateHospital(hospital.hospitalId, hospitalRequest);
    }
    return hospitalService.createHospital(hospitalRequest);
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const errors = validateHospitalForm(formValues);
    setFormErrors(errors);
    if (!hasNoErrors(errors)) {
      return;
    }

    try {
      setIsSaving(true);
      const savedHospital = await saveHospital(buildHospitalRequest(formValues));
      onSaved(savedHospital);
    } catch (error) {
      setErrorMessage(error.message);
      setFormErrors(error.fieldErrors);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="grid-form-2">
        <FormField label="Hospital Name" htmlFor="hospital-name" required error={formErrors.hospitalName}>
          <input id="hospital-name" type="text" name="hospitalName" value={formValues.hospitalName} maxLength={HOSPITAL_NAME_MAX_LENGTH}
            onChange={handleInputChange} className={getInputClass(formErrors.hospitalName)} />
        </FormField>
        <FormField label="Hospital Code" htmlFor="hospital-code" required hint="(saved in capitals)" error={formErrors.hospitalCode}>
          <input id="hospital-code" type="text" name="hospitalCode" value={formValues.hospitalCode} maxLength={HOSPITAL_CODE_MAX_LENGTH}
            onChange={handleInputChange} className={getInputClass(formErrors.hospitalCode) + ' hospitals-code-input'} />
        </FormField>
      </div>

      <FormField label="Address" htmlFor="hospital-address" required error={formErrors.address}>
        <input id="hospital-address" type="text" name="address" value={formValues.address} maxLength={ADDRESS_MAX_LENGTH}
          onChange={handleInputChange} className={getInputClass(formErrors.address)} />
      </FormField>

      <div className="grid-form-2">
        <FormField label="City" htmlFor="hospital-city" required error={formErrors.city}>
          <input id="hospital-city" type="text" name="city" value={formValues.city} maxLength={CITY_MAX_LENGTH}
            onChange={handleInputChange} className={getInputClass(formErrors.city)} />
        </FormField>
        <FormField label="State" htmlFor="hospital-state" required error={formErrors.state}>
          <input id="hospital-state" type="text" name="state" value={formValues.state} maxLength={STATE_MAX_LENGTH}
            onChange={handleInputChange} className={getInputClass(formErrors.state)} />
        </FormField>
      </div>

      <div className="grid-form-2">
        <FormField label="Contact Phone" htmlFor="hospital-phone" required helpText={PHONE_HINT} error={formErrors.contactPhone}>
          <PhoneInput id="hospital-phone" name="contactPhone" value={formValues.contactPhone}
            onValueChange={handlePhoneChange} onBlur={handlePhoneBlur} className={getInputClass(formErrors.contactPhone)} />
        </FormField>
        <FormField label="Official Email" htmlFor="hospital-email" required error={formErrors.email}>
          <input id="hospital-email" type="email" name="email" value={formValues.email} maxLength={EMAIL_MAX_LENGTH}
            placeholder="e.g., admin@hospital.org" onChange={handleInputChange} onBlur={handleEmailBlur}
            className={getInputClass(formErrors.email)} />
        </FormField>
      </div>

      <FormField label="Distance from Central Hub (km)" htmlFor="hospital-distance" hint="(optional)" error={formErrors.distanceFromCentralKm}>
        <input id="hospital-distance" type="number" name="distanceFromCentralKm" min={MIN_DISTANCE_KM} value={formValues.distanceFromCentralKm}
          onChange={handleInputChange} className={getInputClass(formErrors.distanceFromCentralKm)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>
          Cancel
        </button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>
          {isEditMode ? 'Save Changes' : 'Create Branch'}
        </button>
      </div>
    </form>
  );
}

export default HospitalForm;
