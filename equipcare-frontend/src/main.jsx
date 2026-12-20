// The shared design system, copied 1:1 from the prototype (EquipCare_Updated/shared/base.css).
// Imported ONCE here, so every page can use its classes (btn, card, data-table, pill ...).
// IMPORTANT: keep this import FIRST. CSS that loads later wins, so page CSS files
// (imported inside App and the pages) must load after base.css to be able to override it.
import './styles/base.css';
// Small styles for the shared components (Loader, ErrorMessage, form buttons row ...).
import './components/common/common.css';

import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter } from 'react-router-dom';
import App from './App';
import { AuthProvider } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';

// Order matters:
//   BrowserRouter first (AuthProvider uses navigate to go to /signin on logout),
//   ToastProvider next (any page can show a toast),
//   AuthProvider last (it shows a loader until the saved login is checked).
createRoot(document.getElementById('root')).render(
  <StrictMode>
    <BrowserRouter>
      <ToastProvider>
        <AuthProvider>
          <App />
        </AuthProvider>
      </ToastProvider>
    </BrowserRouter>
  </StrictMode>,
);
