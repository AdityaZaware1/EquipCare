import { useState } from 'react';
import ErrorMessage from '../common/ErrorMessage';
import FormField from '../common/FormField';
import * as maintenanceService from '../../services/maintenanceService';
import {
  MAINTENANCE_OUTCOMES,
  MAINTENANCE_OUTCOME_OPTIONS,
  MAINTENANCE_TYPES,
  MAINTENANCE_TYPE_OPTIONS,
  MIN_MAINTENANCE_COST,
} from '../../constants/maintenance';
import { textOrNull } from '../../utils/formValues';
import { getInputClass, hasNoErrors, validateNumberAtLeast, validateRequired } from '../../utils/validators';
import { NOTES_MAX_LENGTH } from '../../constants/validationRules';

const COST_LABEL = 'Service Cost';
const NOTES_LABEL = 'Engineering Notes';

function validateMaintenanceForm(cost, notes) {
  return {
    cost: validateNumberAtLeast(cost, COST_LABEL, MIN_MAINTENANCE_COST),
    notes: validateRequired(notes, NOTES_LABEL),
  };
}

/**
 * "Maintenance" tab of the Record Outcome window.
 * Calls POST /api/maintenance/assets/{assetId}/maintenance with
 * { maintenanceType, outcomeStatus, cost, notes, ticketId }.
 *
 * Props:
 *   asset          -> the AssetResponse
 *   openTicketList -> open tickets of this asset (optional). If any, the user can link the work to one.
 *   onSaved        -> called with the saved MaintenanceRecordResponse
 *   onCancel       -> called when the user clicks Cancel
 */
function MaintenanceOutcomeForm({ asset, openTicketList = [], onSaved, onCancel }) {
  const [maintenanceType, setMaintenanceType] = useState(MAINTENANCE_TYPES.PREVENTIVE);
  const [outcomeStatus, setOutcomeStatus] = useState(MAINTENANCE_OUTCOMES.CLEARED);
  const [cost, setCost] = useState(String(MIN_MAINTENANCE_COST));
  const [ticketId, setTicketId] = useState('');
  const [notes, setNotes] = useState('');
  const [formErrors, setFormErrors] = useState({});
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const errors = validateMaintenanceForm(cost, notes);
    setFormErrors(errors);
    if (!hasNoErrors(errors)) {
      return;
    }

    try {
      setIsSaving(true);
      const savedRecord = await maintenanceService.recordMaintenance(asset.assetId, {
        maintenanceType,
        outcomeStatus,
        cost: Number(cost),
        notes: notes.trim(),
        ticketId: textOrNull(ticketId),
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
        <FormField label="Maintenance Type" htmlFor="maintenance-type" required>
          <select id="maintenance-type" value={maintenanceType} onChange={(event) => setMaintenanceType(event.target.value)}>
            {MAINTENANCE_TYPE_OPTIONS.map((option) => (
              <option key={option.value} value={option.value}>{option.label}</option>
            ))}
          </select>
        </FormField>

        <FormField label={COST_LABEL + ' (₹)'} htmlFor="maintenance-cost" required error={formErrors.cost}>
          <input id="maintenance-cost" type="number" min={MIN_MAINTENANCE_COST} step="0.01" value={cost}
            className={getInputClass(formErrors.cost)} onChange={(event) => setCost(event.target.value)} />
        </FormField>
      </div>

      <FormField label="Outcome" htmlFor="maintenance-outcome" required>
        <select id="maintenance-outcome" value={outcomeStatus} onChange={(event) => setOutcomeStatus(event.target.value)}>
          {MAINTENANCE_OUTCOME_OPTIONS.map((option) => (
            <option key={option.value} value={option.value}>{option.label}</option>
          ))}
        </select>
      </FormField>

      {openTicketList.length > 0 && (
        <FormField label="Linked Maintenance Ticket" htmlFor="maintenance-ticket" hint="(optional)">
          <select id="maintenance-ticket" value={ticketId} onChange={(event) => setTicketId(event.target.value)}>
            <option value="">No ticket</option>
            {openTicketList.map((ticket) => (
              <option key={ticket.ticketId} value={ticket.ticketId}>{ticket.ticketId + ' — ' + ticket.issue}</option>
            ))}
          </select>
        </FormField>
      )}

      <FormField label={NOTES_LABEL} htmlFor="maintenance-notes" required error={formErrors.notes}>
        <textarea id="maintenance-notes" maxLength={NOTES_MAX_LENGTH} rows="3" value={notes} placeholder="Parts replaced, readings, or failure notes"
          className={getInputClass(formErrors.notes)} onChange={(event) => setNotes(event.target.value)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Cancel</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>Save &amp; Sync Inventory Readiness</button>
      </div>
    </form>
  );
}

export default MaintenanceOutcomeForm;
