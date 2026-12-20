import { useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import AuthBrandPanel from './AuthBrandPanel';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import PhoneInput from '../../components/common/PhoneInput';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import * as authService from '../../services/authService';
import { getRoleHomePath } from '../../constants/roles';
import { ROUTE_PATHS } from '../../constants/routePaths';
import {
  ADDRESS_MAX_LENGTH,
  EMAIL_MAX_LENGTH,
  FULL_NAME_MAX_LENGTH,
  MIN_ADDRESS_LENGTH,
  MIN_NAME_LENGTH,
  MIN_PASSWORD_LENGTH,
  ORGANIZATION_NAME_MAX_LENGTH,
  PASSWORD_MAX_LENGTH,
  PHONE_HINT,
} from '../../constants/validationRules';
import {
  validateRequiredText,
  validateEmail,
  validatePhone,
  validatePassword,
  hasNoErrors,
  getInputClass,
} from '../../utils/validators';
import './AuthPages.css';

const SIGN_UP_STEPS = [
  { title: 'Step 1', text: 'Complete this External Renter registration form' },
  { title: 'Step 2', text: 'Sign in with your registered email and password' },
  { title: 'Step 3', text: 'Browse equipment, submit requests, and track deliveries' },
];

const EMPTY_SIGN_UP_FORM = {
  fullName: '',
  organizationName: '',
  email: '',
  phoneNumber: '',
  address: '',
  password: '',
  confirmPassword: '',
};

// Checks every field. Returns { fieldName: 'message' } (empty messages = all good).
function validateSignUpForm(formValues) {
  let confirmPasswordError = '';
  if (formValues.confirmPassword !== formValues.password) {
    confirmPasswordError = 'Passwords do not match.';
  }

  return {
    fullName: validateRequiredText(formValues.fullName, 'Full name', MIN_NAME_LENGTH),
    organizationName: validateRequiredText(formValues.organizationName, 'Hospital or clinic name', MIN_NAME_LENGTH),
    email: validateEmail(formValues.email),
    phoneNumber: validatePhone(formValues.phoneNumber),
    address: validateRequiredText(formValues.address, 'Facility address', MIN_ADDRESS_LENGTH),
    password: validatePassword(formValues.password),
    confirmPassword: confirmPasswordError,
  };
}

// The JSON body for POST /api/auth/register (confirmPassword is only for the screen).
function buildRegisterRequest(formValues) {
  return {
    fullName: formValues.fullName.trim(),
    organizationName: formValues.organizationName.trim(),
    email: formValues.email.trim().toLowerCase(),
    phoneNumber: formValues.phoneNumber.trim(),
    address: formValues.address.trim(),
    password: formValues.password,
  };
}

/**
 * External Renter Sign Up page ("/signup"), ported from EquipCare_Updated/signup.html + signup.js.
 * After a successful sign up, the user is sent to Sign In with a success message.
 */
function SignUpPage() {
  const { user, isLoggedIn } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [formValues, setFormValues] = useState(EMPTY_SIGN_UP_FORM);
  const [formErrors, setFormErrors] = useState({});
  const [hasAcceptedTerms, setHasAcceptedTerms] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  if (isLoggedIn) {
    return <Navigate to={getRoleHomePath(user.roleId)} replace />;
  }

  // One handler for every text input: the input's "name" is the field name.
  function handleInputChange(event) {
    const { name, value } = event.target;
    setFormValues({ ...formValues, [name]: value });
    // Clear the old error of this field while the user is fixing it.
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

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const errors = validateSignUpForm(formValues);
    setFormErrors(errors);
    if (!hasNoErrors(errors)) {
      return;
    }
    if (!hasAcceptedTerms) {
      setErrorMessage('Please accept the Equipment Rental Terms & Privacy Policy.');
      return;
    }

    const registerRequest = buildRegisterRequest(formValues);
    try {
      setIsSubmitting(true);
      await authService.register(registerRequest);
      showToast('Account created! Please sign in.');
      navigate(ROUTE_PATHS.SIGN_IN, { state: { registered: true, email: registerRequest.email } });
    } catch (error) {
      setErrorMessage(error.message);
      setFormErrors(error.fieldErrors);
      setIsSubmitting(false);
    }
  }

  return (
    <main className="auth-view">
      <div className="auth-container">
        <AuthBrandPanel
          subtitle="External Renter Onboarding"
          cardLabel="EXTERNAL RENTER PORTAL ACCESS"
          cardText="Register your hospital, clinic, or care center to rent certified medical equipment. Once registered, sign in to access your Renter Dashboard."
          cardItems={SIGN_UP_STEPS}
        >
          <Link to={ROUTE_PATHS.LANDING} className="btn btn-ghost btn-sm">
            ← Back to Landing Page
          </Link>
          <Link to={ROUTE_PATHS.SIGN_IN} className="btn btn-secondary btn-sm">
            Already have an account? Sign In
          </Link>
        </AuthBrandPanel>

        <div className="auth-form-panel">
          <div className="auth-card">
            <h2>External Renter Sign Up</h2>
            <p className="muted-text">Create your External Renter account to start renting medical equipment.</p>

            <form className="form-stack" noValidate onSubmit={handleSubmit}>
              <div className="grid-form-2">
                <FormField label="Full Name" htmlFor="signup-full-name" required error={formErrors.fullName}>
                  <input type="text" id="signup-full-name" name="fullName" placeholder="e.g., Dr. Riya Sharma" maxLength={FULL_NAME_MAX_LENGTH}
                    value={formValues.fullName} onChange={handleInputChange} className={getInputClass(formErrors.fullName)} />
                </FormField>
                <FormField label="Hospital / Clinic Name" htmlFor="signup-organization" required error={formErrors.organizationName}>
                  <input type="text" id="signup-organization" name="organizationName" placeholder="e.g., City Care Clinic" maxLength={ORGANIZATION_NAME_MAX_LENGTH}
                    value={formValues.organizationName} onChange={handleInputChange} className={getInputClass(formErrors.organizationName)} />
                </FormField>
              </div>

              <div className="grid-form-2">
                <FormField label="Email Address" htmlFor="signup-email" required error={formErrors.email}>
                  <input type="email" id="signup-email" name="email" placeholder="e.g., riya@citycare.org" maxLength={EMAIL_MAX_LENGTH}
                    value={formValues.email} onChange={handleInputChange} onBlur={handleEmailBlur} className={getInputClass(formErrors.email)} />
                </FormField>
                <FormField label="Phone Number" htmlFor="signup-phone" required helpText={PHONE_HINT} error={formErrors.phoneNumber}>
                  <PhoneInput id="signup-phone" name="phoneNumber" value={formValues.phoneNumber}
                    onValueChange={handlePhoneChange} onBlur={handlePhoneBlur} className={getInputClass(formErrors.phoneNumber)} />
                </FormField>
              </div>

              <FormField label="Facility / Delivery Address" htmlFor="signup-address" required error={formErrors.address}>
                <input type="text" id="signup-address" name="address" placeholder="Street, City, State - PIN" maxLength={ADDRESS_MAX_LENGTH}
                  value={formValues.address} onChange={handleInputChange} className={getInputClass(formErrors.address)} />
              </FormField>

              <div className="grid-form-2">
                <FormField label="Password" htmlFor="signup-password" required hint={'(min ' + MIN_PASSWORD_LENGTH + ' chars)'} error={formErrors.password}>
                  <input type="password" id="signup-password" name="password" placeholder="Create password" autoComplete="new-password" maxLength={PASSWORD_MAX_LENGTH}
                    value={formValues.password} onChange={handleInputChange} className={getInputClass(formErrors.password)} />
                </FormField>
                <FormField label="Confirm Password" htmlFor="signup-confirm-password" required error={formErrors.confirmPassword}>
                  <input type="password" id="signup-confirm-password" name="confirmPassword" placeholder="Re-enter password" autoComplete="new-password" maxLength={PASSWORD_MAX_LENGTH}
                    value={formValues.confirmPassword} onChange={handleInputChange} className={getInputClass(formErrors.confirmPassword)} />
                </FormField>
              </div>

              <label className="checkbox-row">
                <input type="checkbox" checked={hasAcceptedTerms} onChange={(event) => setHasAcceptedTerms(event.target.checked)} />
                <span>I agree to EquipCare&apos;s Equipment Rental Terms &amp; Privacy Policy.</span>
              </label>

              <ErrorMessage message={errorMessage} />

              <button type="submit" className="btn btn-primary btn-block" disabled={isSubmitting}>
                {isSubmitting ? 'Creating account...' : 'Create External Renter Account'}
              </button>
            </form>

            <p className="small-text muted-text auth-footer-text">
              Already registered? <Link to={ROUTE_PATHS.SIGN_IN}>Sign in here</Link>
            </p>
          </div>
        </div>
      </div>
    </main>
  );
}

export default SignUpPage;
