import { useEffect } from 'react';

/**
 * Calls onOutsideClick when the user clicks anywhere OUTSIDE the element in elementRef.
 * Used to close popovers (notifications, profile menu) when clicking somewhere else.
 *
 * Usage:
 *   const wrapperRef = useRef(null);
 *   useClickOutside(wrapperRef, () => setIsOpen(false));
 *   <div ref={wrapperRef}>...</div>
 */
export function useClickOutside(elementRef, onOutsideClick) {
  useEffect(() => {
    function handleDocumentClick(event) {
      const element = elementRef.current;
      if (element && !element.contains(event.target)) {
        onOutsideClick();
      }
    }

    document.addEventListener('mousedown', handleDocumentClick);
    return () => document.removeEventListener('mousedown', handleDocumentClick);
  }, [elementRef, onOutsideClick]);
}
