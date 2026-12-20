/**
 * A pop-up window in the middle of the screen, with a dark background behind it.
 *
 * Usage:
 *   const [isFormOpen, setIsFormOpen] = useState(false);
 *   ...
 *   <Modal title="Add Hospital" isOpen={isFormOpen} onClose={() => setIsFormOpen(false)}>
 *     <form>...</form>
 *   </Modal>
 *
 * Props:
 *   title    -> text in the modal header
 *   isOpen   -> show or hide the modal
 *   onClose  -> called when the user clicks the X or the dark background
 *   children -> whatever is written between <Modal> and </Modal>
 */
function Modal({ title, isOpen, onClose, children }) {
  if (!isOpen) {
    return null;
  }

  // Close only when the dark background itself is clicked, not the white box inside it.
  function handleBackdropClick(event) {
    if (event.target === event.currentTarget) {
      onClose();
    }
  }

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" onClick={handleBackdropClick}>
      <div className="app-modal">
        <div className="modal-header">
          <h3 className="modal-title">{title}</h3>
          <button type="button" className="icon-btn" aria-label="Close" onClick={onClose}>
            &times;
          </button>
        </div>
        <div className="modal-body">{children}</div>
      </div>
    </div>
  );
}

export default Modal;
