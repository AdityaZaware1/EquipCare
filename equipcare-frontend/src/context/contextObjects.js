import { createContext } from 'react';

// The "boxes" that hold shared data for the whole app.
// They live in their own file because React's fast refresh works best when
// component files (AuthContext.jsx, ToastContext.jsx) only export components.
//
//   AuthContext  -> filled by <AuthProvider>,  read with useAuth()  (src/hooks/useAuth.js)
//   ToastContext -> filled by <ToastProvider>, read with useToast() (src/hooks/useToast.js)

export const AuthContext = createContext(null);
export const ToastContext = createContext(null);
