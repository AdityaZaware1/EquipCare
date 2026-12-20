import { useState } from 'react';
import ErrorMessage from '../common/ErrorMessage';
import FormField from '../common/FormField';
import * as maintenanceService from '../../services/maintenanceService';
import {
  INSPECTION_CHECKLIST_ITEMS,
  INSPECTION_RESULTS,
  INSPECTION_RESULT_OPTIONS,
  MAX_CHECKLIST_SCORE,
} from '../../constants/maintenance';
import { getInputClass, validateRequired } from '../../utils/validators';
import './InspectionOutcomeForm.css';
import { NOTES_MAX_LENGTH } from '../../constants/validationRules';

const NOTES_LABEL = 'Inspection Findings';

// Every checklist item starts ticked (same as the prototype).
function buildInitialChecklist() {
  const checkedList = [];
  for (let index = 0; index < INSPECTION_CHECKLIST_ITEMS.length; index++) {
    checkedList.push(true);
  }
  return checkedList;
}

// Score 0-100 = percentage of ticked checklist items.
function calculateChecklistScore(checkedList) {
  let tickedCount = 0;
  for (const isChecked of checkedList) {
    if (isChecked) {
      tickedCount = tickedCount + 1;
    }
  }
  return Math.round((tickedCount * MAX_CHECKLIST_SCORE) / checkedList.length);
}

/**
 * "Inspection" tab of the Record Outcome window (also the Conduct Inspection window of the Safety Inspections page).
 * Calls POST /api/maintenance/assets/{assetId}/inspection with { result, checklistScore, notes }.
 * Unticking a checklist item switches the decision to FAILED (a helper copied from the prototype; the user can still change it).
 *
 * Props: asset (AssetResponse), onSaved(savedInspectionRecord), onCancel
 */
function InspectionOutcomeForm({ asset, onSaved, onCancel }) {
  const [checkedList, setCheckedList] = useState(buildInitialChecklist);
  const [result, setResult] = useState(INSPECTION_RESULTS.PASSED);
  const [notes, setNotes] = useState('');
  const [notesError, setNotesError] = useState('');
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  const checklistScore = calculateChecklistScore(checkedList);

  function handleChecklistChange(itemIndex, isChecked) {
    const updatedList = [...checkedList];
    updatedList[itemIndex] = isChecked;
    setCheckedList(updatedList);
    if (!isChecked) {
      setResult(INSPECTION_RESULTS.FAILED);
    }
  }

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
      const savedRecord = await maintenanceService.recordInspection(asset.assetId, {
        result,
        checklistScore,
        notes: notes.trim(),
      });
      onSaved(savedRecord);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setNotesError(saveError.fieldErrors.notes || '');
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <div className="card">
        <div className="card-body inspection-checklist">
          <div className="inspection-checklist-title">
            Biomedical Safety Checklist Verification <span className="muted-text">(score {checklistScore}%)</span>
          </div>
          {INSPECTION_CHECKLIST_ITEMS.map((itemText, itemIndex) => (
            <label key={itemText} className="inspection-checklist-item">
              <input type="checkbox" checked={checkedList[itemIndex]}
                onChange={(event) => handleChecklistChange(itemIndex, event.target.checked)} />
              {itemText}
            </label>
          ))}
        </div>
      </div>

      <FormField label="Inspection Decision" htmlFor="inspection-result" required>
        <select id="inspection-result" value={result} onChange={(event) => setResult(event.target.value)}>
          {INSPECTION_RESULT_OPTIONS.map((option) => (
            <option key={option.value} value={option.value}>{option.label}</option>
          ))}
        </select>
      </FormField>

      <FormField label={NOTES_LABEL} htmlFor="inspection-notes" required error={notesError}>
        <textarea id="inspection-notes" maxLength={NOTES_MAX_LENGTH} rows="3" value={notes}
          placeholder="Document checklist pass observations or specific safety fault..."
          className={getInputClass(notesError)} onChange={(event) => setNotes(event.target.value)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Cancel</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>Record Inspection Outcome</button>
      </div>
    </form>
  );
}

export default InspectionOutcomeForm;
