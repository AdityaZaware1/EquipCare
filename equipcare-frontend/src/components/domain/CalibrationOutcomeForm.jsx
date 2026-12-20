import { useState } from 'react';
import ErrorMessage from '../common/ErrorMessage';
import FormField from '../common/FormField';
import * as maintenanceService from '../../services/maintenanceService';
import {
  CALIBRATION_RESULTS,
  CALIBRATION_RESULTS_NEEDING_CERTIFICATE,
  CALIBRATION_RESULT_OPTIONS,
} from '../../constants/maintenance';
import { textOrNull } from '../../utils/formValues';
import { getInputClass, hasNoErrors, validateRequired } from '../../utils/validators';
import { NOTES_MAX_LENGTH } from '../../constants/validationRules';

const CERTIFICATE_LABEL = 'Calibration Certificate #';
const NOTES_LABEL = 'Test Readings & Engineering Notes';

function validateCalibrationForm(resultStatus, certificateNo, notes) {
  let certificateError = '';
  if (CALIBRATION_RESULTS_NEEDING_CERTIFICATE.includes(resultStatus)) {
    certificateError = validateRequired(certificateNo, CERTIFICATE_LABEL);
  }
  return {
    certificateNo: certificateError,
    notes: validateRequired(notes, NOTES_LABEL),
  };
}

/**
 * "Calibration" tab of the Record Outcome window (also the Calibrate window of the Calibration Schedule page).
 * Calls POST /api/maintenance/assets/{assetId}/calibration with { resultStatus, certificateNo, notes }.
 * The certificate number is only needed for VALID / DUE_SOON results.
 *
 * Props: asset (AssetResponse), onSaved(savedCalibrationRecord), onCancel
 */
function CalibrationOutcomeForm({ asset, onSaved, onCancel }) {
  const [resultStatus, setResultStatus] = useState(CALIBRATION_RESULTS.VALID);
  const [certificateNo, setCertificateNo] = useState('');
  const [notes, setNotes] = useState('');
  const [formErrors, setFormErrors] = useState({});
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  const isCertificateNeeded = CALIBRATION_RESULTS_NEEDING_CERTIFICATE.includes(resultStatus);

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const errors = validateCalibrationForm(resultStatus, certificateNo, notes);
    setFormErrors(errors);
    if (!hasNoErrors(errors)) {
      return;
    }

    try {
      setIsSaving(true);
      const savedRecord = await maintenanceService.recordCalibration(asset.assetId, {
        resultStatus,
        certificateNo: textOrNull(certificateNo),
        notes: notes.trim(),
      });
      onSaved(savedRecord);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setFormErrors(saveError.fieldErrors);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="grid-form-2">
        <FormField label="Calibration Outcome" htmlFor="calibration-result" required>
          <select id="calibration-result" value={resultStatus} onChange={(event) => setResultStatus(event.target.value)}>
            {CALIBRATION_RESULT_OPTIONS.map((option) => (
              <option key={option.value} value={option.value}>{option.label}</option>
            ))}
          </select>
        </FormField>

        <FormField label={CERTIFICATE_LABEL} htmlFor="calibration-certificate" required={isCertificateNeeded}
          hint={isCertificateNeeded ? '' : '(optional)'} error={formErrors.certificateNo}>
          <input id="calibration-certificate" type="text" value={certificateNo} placeholder="e.g., CAL-CERT-2026-0001"
            className={getInputClass(formErrors.certificateNo)} onChange={(event) => setCertificateNo(event.target.value)} />
        </FormField>
      </div>

      <FormField label={NOTES_LABEL} htmlFor="calibration-notes" required error={formErrors.notes}>
        <textarea id="calibration-notes" maxLength={NOTES_MAX_LENGTH} rows="3" value={notes}
          placeholder="e.g., Pressure transducer verified ±0.5 cmH2O; flow sensor calibrated across range."
          className={getInputClass(formErrors.notes)} onChange={(event) => setNotes(event.target.value)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Cancel</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>Record Calibration &amp; Sync Inventory</button>
      </div>
    </form>
  );
}

export default CalibrationOutcomeForm;
