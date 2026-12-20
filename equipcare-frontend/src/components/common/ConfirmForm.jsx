import { useState } from 'react';
import ErrorMessage from './ErrorMessage';

/**
 * A simple "Are you sure?" body for a Modal: a text, a Back button and a confirm button.
 * Used for actions that need no input, for example "Cancel Extension" or "Complete Return".
 * The server's error message (for example the readiness reasons) is shown under the text.
 *
 * Usage:
 *   <Modal title="Cancel Extension" isOpen onClose={close}>
 *     <ConfirmForm introText="Withdraw this extension request?" confirmLabel="Cancel Extension"
 *       onConfirm={() => extensionService.cancelExtension(extensionId)} onSaved={handleCancelled} onCancel={close} />
 *   </Modal>
 *
 * Props:
 *   introText    -> the question / explanation
 *   calloutClass -> optional callout colour class (default 'callout-warn')
 *   confirmLabel -> text of the confirm button
 *   confirmClass -> optional button classes (default 'btn btn-danger')
 *   onConfirm    -> async function that calls the API and returns its result
 *   onSaved      -> called with the API result after success
 *   onCancel     -> called when the user clicks "Back"
 */
function ConfirmForm({ introText, calloutClass = 'callout-warn', confirmLabel, confirmClass = 'btn btn-danger', onConfirm, onSaved, onCancel }) {
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');
    try {
      setIsSaving(true);
      const result = await onConfirm();
      onSaved(result);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className={'callout ' + calloutClass}>
        <span>{introText}</span>
      </div>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Back</button>
        <button type="submit" className={confirmClass} disabled={isSaving}>{confirmLabel}</button>
      </div>
    </form>
  );
}

export default ConfirmForm;
