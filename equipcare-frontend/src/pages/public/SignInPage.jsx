import { useState } from 'react';
import { Link, Navigate, useLocation } from 'react-router-dom';
import AuthBrandPanel from './AuthBrandPanel';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import { useAuth } from '../../hooks/useAuth';
import { getRoleHomePath } from '../../constants/roles';
import { ROUTE_PATHS } from '../../constants/routePaths';
import { MIN_LOGIN_ID_LENGTH } from '../../constants/validationRules';
import './AuthPages.css';

const SIGN_IN_INFO_ITEMS = [
  { title: 'Governance Layer', text: 'Group Admin, Centralized Inventory Manager' },
  { title: 'Hospital Network Layer', text: 'Hospital Managers, Maintenance Team, Cleaning & Sanitization Team, Logistics Team' },
  { title: 'External Marketplace', text: 'External Renters (Hospital-Scoped Rentals, Maintenance & Cart Portal)' },
];

/**
 * Sign In page ("/signin"), ported from EquipCare_Updated/signin.html + login.js.
 * The user types an email or user id + password. After login, they go to their role's home page.
 */
function SignInPage() {
  const { user, isLoggedIn, login } = useAuth();
  const location = useLocation();

  // The Sign Up page sends { registered: true, email } here after a successful sign up.
  const signUpState = location.state || {};

  const [loginId, setLoginId] = useState(signUpState.email || '');
  const [password, setPassword] = useState('');
  const [errorMessage, setErrorMessage] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  // Already logged in (or just logged in): go to the user's home page.
  if (isLoggedIn) {
    return <Navigate to={getRoleHomePath(user.roleId)} replace />;
  }

  // Returns an error message, or '' if the form is fine.
  function validateForm() {
    if (loginId.trim().length < MIN_LOGIN_ID_LENGTH) {
      return 'Please enter your User ID or registered email address.';
    }
    if (!password) {
      return 'Please enter your password.';
    }
    return '';
  }

  async function handleSubmit(event) {
    event.preventDefault();

    const validationMessage = validateForm();
    setErrorMessage(validationMessage);
    if (validationMessage) {
      return;
    }

    try {
      setIsSubmitting(true);
      // On success, AuthContext stores the user and the "isLoggedIn" check above redirects.
      await login(loginId.trim(), password);
    } catch (error) {
      setErrorMessage(error.message);
      setIsSubmitting(false);
    }
  }

  return (
    <main className="auth-view">
      <div className="auth-container">
        <AuthBrandPanel
          subtitle="Centralized Multi-Hospital Medical Equipment Platform"
          cardLabel="ROLE-BASED ACCESS & PORTALS"
          cardText="Sign in with your organization credentials or External Renter account. EquipCare automatically routes you to your authorized stakeholder dashboard."
          cardItems={SIGN_IN_INFO_ITEMS}
        >
          <Link to={ROUTE_PATHS.LANDING} className="btn btn-ghost btn-sm">
            ← Back to Landing Page
          </Link>
          <Link to={ROUTE_PATHS.SIGN_UP} className="btn btn-primary btn-sm">
            New External Renter? Sign Up
          </Link>
        </AuthBrandPanel>

        <div className="auth-form-panel">
          <div className="auth-card">
            <h2>Sign in to EquipCare</h2>
            <p className="muted-text">Sign in with your User ID or registered email and your password.</p>

            {signUpState.registered && (
              <div className="callout callout-teal auth-success-banner">
                <span>
                  Account created successfully! Sign in below to open your <strong>Renter Dashboard</strong>.
                </span>
              </div>
            )}

            <form className="form-stack" noValidate onSubmit={handleSubmit}>
              <FormField label="User ID or Registered Email" htmlFor="signin-login-id" required>
                <input
                  type="text"
                  id="signin-login-id"
                  autoComplete="username"
                  placeholder="Enter your User ID or Email"
                  value={loginId}
                  onChange={(event) => setLoginId(event.target.value)}
                />
              </FormField>

              <FormField label="Password" htmlFor="signin-password" required>
                <input
                  type="password"
                  id="signin-password"
                  autoComplete="current-password"
                  placeholder="Enter your password"
                  value={password}
                  onChange={(event) => setPassword(event.target.value)}
                />
              </FormField>

              <ErrorMessage message={errorMessage} />

              <button type="submit" className="btn btn-primary btn-block" disabled={isSubmitting}>
                {isSubmitting ? 'Signing in...' : 'Sign In & Open Stakeholder Portal'}
              </button>
            </form>

            <p className="small-text muted-text auth-footer-text">
              External healthcare partner? <Link to={ROUTE_PATHS.SIGN_UP}>Create an External Renter account</Link>
            </p>
          </div>
        </div>
      </div>
    </main>
  );
}

export default SignInPage;
