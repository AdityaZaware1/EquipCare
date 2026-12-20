import { useState } from 'react';
import { TOAST_DURATION_MS, TOAST_TYPES } from '../constants/uiSettings';
import { ToastContext } from './contextObjects';

// Every toast needs a unique number for React's "key".
let nextToastId = 1;

/**
 * Small messages in the bottom-right corner, for example "Hospital saved".
 * They disappear by themselves after a few seconds.
 *
 * Usage in any component:
 *   const { showToast } = useToast();
 *   showToast('Hospital saved');
 *   showToast('Could not save', TOAST_TYPES.ERROR);
 */
export function ToastProvider({ children }) {
  const [toastList, setToastList] = useState([]);

  function removeToast(toastId) {
    setToastList((currentList) => currentList.filter((toast) => toast.id !== toastId));
  }

  function showToast(message, type = TOAST_TYPES.SUCCESS) {
    const newToast = { id: nextToastId, message, type };
    nextToastId = nextToastId + 1;

    setToastList((currentList) => [...currentList, newToast]);
    setTimeout(() => removeToast(newToast.id), TOAST_DURATION_MS);
  }

  return (
    <ToastContext.Provider value={{ showToast }}>
      {children}
      <div className="toast-container" aria-live="polite">
        {toastList.map((toast) => (
          <div key={toast.id} className={'toast ' + toast.type}>
            {toast.message}
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  );
}
