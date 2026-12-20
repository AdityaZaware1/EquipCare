import { useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import PhoneInput from '../../components/common/PhoneInput';
import * as userService from '../../services/userService';
import { ROLES } from '../../constants/roles';
import { RECORD_STATUS } from '../../constants/statuses';
import {
  EMAIL_MAX_LENGTH,
  FULL_NAME_MAX_LENGTH,
  MIN_NAME_LENGTH,
  MIN_PASSWORD_LENGTH,
  PASSWORD_MAX_LENGTH,
  PHONE_HINT,
} from '../../constants/validationRules';
import { cleanPhoneForEditing } from '../../utils/formValues';
import {
  validateRequired,
  validateRequiredText,
  validateEmail,
  validatePhone,
  validatePassword,
  hasNoErrors,
  getInputClass,
} from '../../utils/validators';

// Value of the "None / Central Organization" option in the hospital dropdown.
const CENTRAL_ORGANIZATION_VALUE = '';

function buildInitialValues(employee) {
  if (!employee) {
    return { fullName: '', email: '', phoneNumber: '', roleId: '', hospitalId: CENTRAL_ORGANIZATION_VALUE, password: '' };
  }
  return {
    fullName: employee.fullName,
    email: employee.email,
    // Old values like "+91-98480-10002" are cleaned to digits so the user can fix them.
    phoneNumber: cleanPhoneForEditing(employee.phoneNumber),
    roleId: employee.roleId,
    hospitalId: employee.hospitalId || CENTRAL_ORGANIZATION_VALUE,
    password: '',
  };
}

// Roles an employee can get: active, and not the External Renter role.
// When editing, the employee's current role is kept in the list so the dropdown is never blank.
function getSelectableRoles(roleList, currentRoleId) {
  const selectableRoles = [];
  for (const role of roleList) {
    const isExternalRole = role.roleId === ROLES.EXTERNAL_RENTER;
    const isActive = role.status === RECORD_STATUS.ACTIVE;
    const isCurrentRole = role.roleId === currentRoleId;
    if (!isExternalRole && (isActive || isCurrentRole)) {
      selectableRoles.push(role);
    }
  }
  return selectableRoles;
}

// Text of one hospital option, for example "Metro Care General Hospital (MCGH)".
function getHospitalOptionText(hospital) {
  let text = hospital.hospitalName + ' (' + hospital.hospitalCode + ')';
  if (hospital.status !== RECORD_STATUS.ACTIVE) {
    text = text + ' - Inactive';
  }
  return text;
}

function validateEmployeeForm(formValues, isEditMode) {
  const errors = {
    fullName: validateRequiredText(formValues.fullName, 'Full name', MIN_NAME_LENGTH),
    phoneNumber: validatePhone(formValues.phoneNumber),
    roleId: validateRequired(formValues.roleId, 'Role'),
  };
  // Email and password are only set when creating (the contract does not change them on edit).
  if (!isEditMode) {
    errors.email = validateEmail(formValues.email);
    errors.password = validatePassword(formValues.password);
  }
  return errors;
}

// The JSON body: CreateUserRequest when creating, UpdateUserRequest when editing.
function buildUserRequest(formValues, isEditMode) {
  let hospitalId = null;
  if (formValues.hospitalId !== CENTRAL_ORGANIZATION_VALUE) {
    hospitalId = formValues.hospitalId;
  }

  const request = {
    fullName: formValues.fullName.trim(),
    phoneNumber: formValues.phoneNumber.trim(),
    roleId: formValues.roleId,
    hospitalId: hospitalId,
  };
  if (!isEditMode) {
    request.email = formValues.email.trim().toLowerCase();
    request.password = formValues.password;
  }
  return request;
}

/**
 * Create / edit form for an internal employee (shown inside a Modal on the Employees page).
 *
 * Props:
 *   employee     -> the employee to edit, or null to create a new one
 *   roleList     -> all roles (for the Role dropdown)
 *   hospitalList -> all hospitals (for the Hospital dropdown)
 *   onSaved      -> called with the saved employee after the API call succeeds
 *   onCancel     -> called when the user clicks Cancel
 */
function EmployeeForm({ employee, roleList, hospitalList, onSaved, onCancel }) {
  const [formValues, setFormValues] = useState(buildInitialValues(employee));
  const [formErrors, setFormErrors] = useState({});
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  const isEditMode = employee !== null;
  let originalRoleId = '';
  if (isEditMode) {
    originalRoleId = employee.roleId;
  }
  const selectableRoles = getSelectableRoles(roleList, originalRoleId);

  function handleInputChange(event) {
    const { name, value } = event.target;
    setFormValues({ ...formValues, [name]: value });
    setFormErrors({ ...formErrors, [name]: '' });
  }

  function handlePhoneChange(digits) {
    setFormValues({ ...formValues, phoneNumber: digits });
    setFormErrors({ ...formErrors, phoneNumber: '' });
  }

  // Shows the phone / email error as soon as the user leaves the field.
  function handlePhoneBlur() {
    setFormErrors({ ...formErrors, phoneNumber: validatePhone(formValues.phoneNumber) });
  }

  function handleEmailBlur() {
    setFormErrors({ ...formErrors, email: validateEmail(formValues.email) });
  }

  async function saveEmployee(userRequest) {
    if (isEditMode) {
      return userService.updateUser(employee.userId, userRequest);
    }
    return userService.createUser(userRequest);
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const errors = validateEmployeeForm(formValues, isEditMode);
    setFormErrors(errors);
    if (!hasNoErrors(errors)) {
      return;
    }

    try {
      setIsSaving(true);
      const savedEmployee = await saveEmployee(buildUserRequest(formValues, isEditMode));
      onSaved(savedEmployee);
    } catch (error) {
      setErrorMessage(error.message);
      setFormErrors(error.fieldErrors);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="grid-form-2">
        <FormField label="Full Name" htmlFor="employee-name" required error={formErrors.fullName}>
          <input id="employee-name" type="text" name="fullName" value={formValues.fullName} maxLength={FULL_NAME_MAX_LENGTH}
            onChange={handleInputChange} className={getInputClass(formErrors.fullName)} />
        </FormField>
        <FormField label="Unique Email" htmlFor="employee-email" required={!isEditMode}
          hint={isEditMode ? '(cannot be changed)' : ''} error={formErrors.email}>
          <input id="employee-email" type="email" name="email" value={formValues.email} disabled={isEditMode}
            maxLength={EMAIL_MAX_LENGTH} placeholder="e.g., name@hospital.org"
            onChange={handleInputChange} onBlur={isEditMode ? undefined : handleEmailBlur}
            className={getInputClass(formErrors.email)} />
        </FormField>
      </div>

      <div className="grid-form-2">
        <FormField label="Phone Number" htmlFor="employee-phone" required helpText={PHONE_HINT} error={formErrors.phoneNumber}>
          <PhoneInput id="employee-phone" name="phoneNumber" value={formValues.phoneNumber}
            onValueChange={handlePhoneChange} onBlur={handlePhoneBlur} className={getInputClass(formErrors.phoneNumber)} />
        </FormField>
        <FormField label="Role" htmlFor="employee-role" required error={formErrors.roleId}>
          <select id="employee-role" name="roleId" value={formValues.roleId}
            onChange={handleInputChange} className={getInputClass(formErrors.roleId)}>
            <option value="">Select a role</option>
            {selectableRoles.map((role) => (
              <option key={role.roleId} value={role.roleId}>
                {role.roleName}
              </option>
            ))}
          </select>
        </FormField>
      </div>

      <div className="grid-form-2">
        <FormField label="Assigned Hospital" htmlFor="employee-hospital" hint="(empty for central staff)" error={formErrors.hospitalId}>
          <select id="employee-hospital" name="hospitalId" value={formValues.hospitalId}
            onChange={handleInputChange} className={getInputClass(formErrors.hospitalId)}>
            <option value={CENTRAL_ORGANIZATION_VALUE}>None / Central Organization</option>
            {hospitalList.map((hospital) => (
              <option key={hospital.hospitalId} value={hospital.hospitalId}>
                {getHospitalOptionText(hospital)}
              </option>
            ))}
          </select>
        </FormField>

        {!isEditMode && (
          <FormField label="Password" htmlFor="employee-password" required hint={'(min ' + MIN_PASSWORD_LENGTH + ' chars)'} error={formErrors.password}>
            <input id="employee-password" type="password" name="password" autoComplete="new-password" value={formValues.password} maxLength={PASSWORD_MAX_LENGTH}
              onChange={handleInputChange} className={getInputClass(formErrors.password)} />
          </FormField>
        )}
      </div>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>
          Cancel
        </button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>
          {isEditMode ? 'Save Changes' : 'Create Employee Account'}
        </button>
      </div>
    </form>
  );
}

export default EmployeeForm;
