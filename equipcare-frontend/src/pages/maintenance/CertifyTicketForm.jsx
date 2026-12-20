import { useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import AssetSummaryCallout from '../../components/domain/AssetSummaryCallout';
import * as maintenanceService from '../../services/maintenanceService';
import { ASSET_CONDITIONS } from '../../constants/inventory';
import { CERTIFIED_CONDITION_OPTIONS } from '../../constants/maintenance';
import { getLocationName } from '../../utils/lookups';
import { getInputClass, validateRequired } from '../../utils/validators';
import { NOTES_MAX_LENGTH } from '../../constants/validationRules';

const NOTES_LABEL = 'Biomedical Work & Test Notes';

/**
 * "Certify & Complete" form for a maintenance ticket, ported from the prototype's openRentalCertModal
 * (EquipCare_Updated/maintenance-team/maintenance-queue.js).
 * Calls POST /api/maintenance/tickets/{ticketId}/certify with { certifiedCondition, notes }.
 * The server completes the ticket, issues the certificate number and clears the asset's maintenance.
 *
 * Props: ticket (TicketResponse), hospitalList, onSaved(updatedTicket), onCancel
 */
function CertifyTicketForm({ ticket, hospitalList, onSaved, onCancel }) {
  const [certifiedCondition, setCertifiedCondition] = useState(ASSET_CONDITIONS.GOOD);
  const [notes, setNotes] = useState('');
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
      const updatedTicket = await maintenanceService.certifyTicket(ticket.ticketId, {
        certifiedCondition,
        notes: notes.trim(),
      });
      onSaved(updatedTicket);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setNotesError(saveError.fieldErrors.notes || '');
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <AssetSummaryCallout assetId={ticket.assetId} equipmentName={ticket.equipmentName} serialNumber={ticket.serialNumber}
        locationName={getLocationName(hospitalList, ticket.hospitalId)} extraText={'Ticket: ' + ticket.ticketId} />

      <FormField label="Post-Service Equipment Condition" htmlFor="certify-condition" required>
        <select id="certify-condition" value={certifiedCondition} onChange={(event) => setCertifiedCondition(event.target.value)}>
          {CERTIFIED_CONDITION_OPTIONS.map((option) => (
            <option key={option.value} value={option.value}>{option.label}</option>
          ))}
        </select>
      </FormField>

      <FormField label={NOTES_LABEL} htmlFor="certify-notes" required error={notesError}>
        <textarea id="certify-notes" maxLength={NOTES_MAX_LENGTH} rows="3" value={notes} className={getInputClass(notesError)}
          placeholder="Specify parts inspected/replaced, functional test results..."
          onChange={(event) => setNotes(event.target.value)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Cancel</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>Issue Maintenance Certificate</button>
      </div>
    </form>
  );
}

export default CertifyTicketForm;
