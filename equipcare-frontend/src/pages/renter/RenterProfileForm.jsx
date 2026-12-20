import { useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import PhoneInput from '../../components/common/PhoneInput';
import * as renterProfileService from '../../services/renterProfileService';
import { ORGANIZATION_TYPE_SUGGESTIONS } from '../../constants/rental';
import {
  ADDRESS_MAX_LENGTH,
  FULL_NAME_MAX_LENGTH,
  MIN_ADDRESS_LENGTH,
  MIN_NAME_LENGTH,
  ORGANIZATION_NAME_MAX_LENGTH,
  ORGANIZATION_TYPE_MAX_LENGTH,
  PHONE_HINT,
  RENTER_CITY_MAX_LENGTH,
} from '../../constants/validationRules';
import { formatPhone } from '../../utils/format';
import { cleanPhoneForEditing, textOrNull } from '../../utils/formValues';
import { getInputClass, hasNoErrors, validatePhone, validateRequiredText } from '../../utils/validators';

const ORGANIZATION_TYPE_LIST_ID = 'renter-profile-organization-types';

// The editable fields of a profile, as text for the inputs.
function buildFormValues(profile) {
  return {
    fullName: profile.fullName || '',
    // Old values like "+91 98480 10002" are cleaned to digits so the user can fix them.
    phone: cleanPhoneForEditing(profile.phone),
    organizationName: profile.organizationName || '',
    organizationType: profile.organizationType || '',
    address: profile.address || '',
    city: profile.city || '',
  };
}

// Same rules as sign up (docs/phase-1-api-contract.md); the server checks again.
function validateForm(formValues) {
  const errors = {};
  errors.fullName = validateRequiredText(formValues.fullName, 'Full name', MIN_NAME_LENGTH);
  errors.phone = validatePhone(formValues.phone);
  errors.organizationName = validateRequiredText(formValues.organizationName, 'Organization name', MIN_NAME_LENGTH);
  errors.address = validateRequiredText(formValues.address, 'Address', MIN_ADDRESS_LENGTH);
  return errors;
}

/**
 * "Renter Profile Details" form on My Profile & Cart, ported from EquipCare_Updated/external-renter/profile-cart.html.
 * Read-only until "Edit Profile" is clicked. Saves with PUT /api/auth/me/profile (only the caller's own row).
 * The email is shown but cannot be changed.
 *
 * Props:
 *   profile -> the RenterProfileResponse
 *   onSaved -> called with the updated RenterProfileResponse
 */
function RenterProfileForm({ profile, onSaved }) {
  const [isEditing, setIsEditing] = useState(false);
  const [formValues, setFormValues] = useState(buildFormValues(profile));
  const [formErrors, setFormErrors] = useState({});
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  function handleChange(event) {
    const { name, value } = event.target;
    setFormValues({ ...formValues, [name]: value });
    setFormErrors({ ...formErrors, [name]: '' });
  }

  function handlePhoneChange(digits) {
    setFormValues({ ...formValues, phone: digits });
    setFormErrors({ ...formErrors, phone: '' });
  }

  // Shows the phone error as soon as the user leaves the field.
  function handlePhoneBlur() {
    setFormErrors({ ...formErrors, phone: validatePhone(formValues.phone) });
  }

  // "Cancel" throws away the changes and shows the saved values again.
  function handleCancelEdit() {
    setFormValues(buildFormValues(profile));
    setFormErrors({});
    setErrorMessage('');
    setIsEditing(false);
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const errors = validateForm(formValues);
    setFormErrors(errors);
    if (!hasNoErrors(errors)) {
      return;
    }

    try {
      setIsSaving(true);
      const savedProfile = await renterProfileService.updateMyProfile({
        fullName: formValues.fullName.trim(),
        phone: formValues.phone.trim(),
        organizationName: formValues.organizationName.trim(),
        organizationType: textOrNull(formValues.organizationType),
        address: formValues.address.trim(),
        city: textOrNull(formValues.city),
      });
      setFormValues(buildFormValues(savedProfile));
      setIsEditing(false);
      onSaved(savedProfile);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setFormErrors(saveError.fieldErrors);
    } finally {
      setIsSaving(false);
    }
  }

  const isReadOnly = !isEditing;

  return (
    <div className="card">
      <div className="card-header">
        <h2 className="card-title">Renter Profile Details</h2>
        {isReadOnly && (
          <button type="button" className="btn btn-primary btn-sm" onClick={() => setIsEditing(true)}>✎ Edit Profile</button>
        )}
      </div>
      <div className="card-body">
        <form className="form-stack" noValidate onSubmit={handleSubmit}>
          <div className="grid-form-2">
            <FormField label="Full Name" htmlFor="renter-profile-name" required error={formErrors.fullName}>
              <input id="renter-profile-name" name="fullName" type="text" value={formValues.fullName} readOnly={isReadOnly}
                maxLength={FULL_NAME_MAX_LENGTH}
                onChange={handleChange} className={getInputClass(formErrors.fullName)} />
            </FormField>

            <FormField label="Email" htmlFor="renter-profile-email" hint="(cannot be changed)">
              <input id="renter-profile-email" type="email" value={profile.email} readOnly />
            </FormField>

            {/* Read-only view shows the nice "+91 98480 10002" format; edit mode shows the 10 digits. */}
            {isReadOnly ? (
              <FormField label="Phone Number" htmlFor="renter-profile-phone" required>
                <input id="renter-profile-phone" type="text" value={formatPhone(profile.phone)} readOnly />
              </FormField>
            ) : (
              <FormField label="Phone Number" htmlFor="renter-profile-phone" required helpText={PHONE_HINT} error={formErrors.phone}>
                <PhoneInput id="renter-profile-phone" name="phone" value={formValues.phone}
                  onValueChange={handlePhoneChange} onBlur={handlePhoneBlur} className={getInputClass(formErrors.phone)} />
              </FormField>
            )}

            <FormField label="User ID" htmlFor="renter-profile-user-id">
              <input id="renter-profile-user-id" type="text" value={profile.userId} readOnly className="mono" />
            </FormField>

            <FormField label="Organization / Clinic Name" htmlFor="renter-profile-org" required error={formErrors.organizationName}>
              <input id="renter-profile-org" name="organizationName" type="text" value={formValues.organizationName}
                maxLength={ORGANIZATION_NAME_MAX_LENGTH}
                readOnly={isReadOnly} onChange={handleChange} className={getInputClass(formErrors.organizationName)} />
            </FormField>

            <FormField label="Organization Type" htmlFor="renter-profile-org-type" error={formErrors.organizationType}>
              <input id="renter-profile-org-type" name="organizationType" type="text" list={ORGANIZATION_TYPE_LIST_ID} maxLength={ORGANIZATION_TYPE_MAX_LENGTH}
                value={formValues.organizationType} readOnly={isReadOnly} placeholder="e.g., Clinic" onChange={handleChange} />
              <datalist id={ORGANIZATION_TYPE_LIST_ID}>
                {ORGANIZATION_TYPE_SUGGESTIONS.map((organizationType) => (
                  <option key={organizationType} value={organizationType} />
                ))}
              </datalist>
            </FormField>

            <FormField label="Address" htmlFor="renter-profile-address" required error={formErrors.address}>
              <input id="renter-profile-address" name="address" type="text" value={formValues.address} readOnly={isReadOnly}
                maxLength={ADDRESS_MAX_LENGTH}
                onChange={handleChange} className={getInputClass(formErrors.address)} />
            </FormField>

            <FormField label="City" htmlFor="renter-profile-city" error={formErrors.city}>
              <input id="renter-profile-city" name="city" type="text" value={formValues.city} readOnly={isReadOnly}
                maxLength={RENTER_CITY_MAX_LENGTH}
                onChange={handleChange} />
            </FormField>
          </div>

          <ErrorMessage message={errorMessage} />

          {isEditing && (
            <div className="form-actions">
              <button type="button" className="btn btn-secondary btn-sm" onClick={handleCancelEdit} disabled={isSaving}>Cancel</button>
              <button type="submit" className="btn btn-primary btn-sm" disabled={isSaving}>Save Changes</button>
            </div>
          )}
        </form>
      </div>
    </div>
  );
}

export default RenterProfileForm;
