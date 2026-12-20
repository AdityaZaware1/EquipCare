import { useState } from 'react';
import Modal from '../common/Modal';
import ErrorMessage from '../common/ErrorMessage';
import FormField from '../common/FormField';
import AssetSummaryCallout from './AssetSummaryCallout';
import * as sanitizationService from '../../services/sanitizationService';
import {
  DEFAULT_SANITIZATION_NOTES,
  SANITIZATION_CONDITION_OPTIONS,
  SANITIZATION_PROTOCOL_OPTIONS,
} from '../../constants/maintenance';
import { textOrNull } from '../../utils/formValues';
import { getInputClass, validateRequired } from '../../utils/validators';
import { NOTES_MAX_LENGTH } from '../../constants/validationRules';

const NOTES_LABEL = 'Sanitization Verification Notes';

/**
 * "Sanitize & Issue Certificate" window of the Sanitization Team, ported from the prototype's
 * openSanitizeModal (EquipCare_Updated/sanitization-team/sanitization-queue.html).
 * Calls POST /api/maintenance/sanitization/assets/{assetId} with { requestId, protocol, condition, notes }.
 * An empty protocol / condition is sent as null: the server then uses its default protocol / keeps the condition.
 *
 * Usage:
 *   <SanitizeModal target={sanitizeTarget} onClose={() => setSanitizeTarget(null)} onSaved={handleCertified} />
 *
 * Props:
 *   target  -> { assetId, equipmentName, serialNumber, locationName, requestId (optional) } (null = closed)
 *   onClose -> called when the window is closed
 *   onSaved -> called with the new SanitizationRecordResponse (the certificate)
 */
function SanitizeForm({ target, onClose, onSaved }) {
  const [protocol, setProtocol] = useState('');
  const [condition, setCondition] = useState('');
  const [notes, setNotes] = useState(DEFAULT_SANITIZATION_NOTES);
  const [notesError, setNotesError] = useState('');
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const requiredError = validateRequired(notes, NOTES_LABEL);
    setNotesError(requiredError);
    if (requiredError) {
      return;
    }

    try {
      setIsSaving(true);
      const certificate = await sanitizationService.sanitizeAsset(target.assetId, {
        requestId: textOrNull(target.requestId),
        protocol: textOrNull(protocol),
        condition: textOrNull(condition),
        notes: notes.trim(),
      });
      onSaved(certificate);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setNotesError(saveError.fieldErrors.notes || '');
      setIsSaving(false);
    }
  }

  let requestText = '';
  if (target.requestId) {
    requestText = 'Request: ' + target.requestId;
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <AssetSummaryCallout assetId={target.assetId} equipmentName={target.equipmentName} serialNumber={target.serialNumber}
        locationName={target.locationName} extraText={requestText} />

      <FormField label="Disinfection Protocol" htmlFor="sanitize-protocol" required>
        <select id="sanitize-protocol" value={protocol} onChange={(event) => setProtocol(event.target.value)}>
          {SANITIZATION_PROTOCOL_OPTIONS.map((option) => (
            <option key={option.value} value={option.value}>{option.label}</option>
          ))}
        </select>
      </FormField>

      <FormField label="Equipment Condition" htmlFor="sanitize-condition" hint="(optional)">
        <select id="sanitize-condition" value={condition} onChange={(event) => setCondition(event.target.value)}>
          {SANITIZATION_CONDITION_OPTIONS.map((option) => (
            <option key={option.value} value={option.value}>{option.label}</option>
          ))}
        </select>
      </FormField>

      <FormField label={NOTES_LABEL} htmlFor="sanitize-notes" required error={notesError}>
        <textarea id="sanitize-notes" maxLength={NOTES_MAX_LENGTH} rows="3" value={notes} className={getInputClass(notesError)}
          onChange={(event) => setNotes(event.target.value)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onClose} disabled={isSaving}>Cancel</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>Generate Sanitization Certificate</button>
      </div>
    </form>
  );
}

function SanitizeModal({ target, onClose, onSaved }) {
  if (!target) {
    return null;
  }
  return (
    <Modal title={'Sanitize & Issue Certificate — ' + target.assetId} isOpen onClose={onClose}>
      {/* key: a fresh form (default notes) for every asset / request */}
      <SanitizeForm key={target.assetId + (target.requestId || '')} target={target} onClose={onClose} onSaved={onSaved} />
    </Modal>
  );
}

export default SanitizeModal;
