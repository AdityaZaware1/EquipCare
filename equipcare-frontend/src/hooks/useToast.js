import { useContext } from 'react';
import { ToastContext } from '../context/contextObjects';

// Gives you { showToast } from ToastContext.
// Usage: const { showToast } = useToast();
export function useToast() {
  return useContext(ToastContext);
}
