import { useState } from 'react';
import ErrorMessage from '../common/ErrorMessage';
import FormField from '../common/FormField';
import PhoneInput from '../common/PhoneInput';
import AssetSummaryCallout from './AssetSummaryCallout';
import * as maintenanceService from '../../services/maintenanceService';
import { useAuth } from '../../hooks/useAuth';
import { DEFAULT_TICKET_EXPECTED_DAYS, TICKET_ISSUE_OPTIONS } from '../../constants/maintenance';
import { addDaysToToday, getTodayIsoDate } from '../../utils/format';
import { NOTES_MAX_LENGTH, PHONE_HINT } from '../../constants/validationRules';
import { cleanPhoneForEditing, textOrNull } from '../../utils/formValues';
import {
  getInputClass,
  hasNoErrors,
  validateDateNotInPast,
  validateOptionalPhone,
  validateRequired,
} from '../../utils/validators';

const DESCRIPTION_LABEL = 'Issue Description';
const DATE_LABEL = 'Expected Maintenance Date';

function validateTicketForm(description, expectedDate, contactPhone) {
  return {
    description: validateRequired(description, DESCRIPTION_LABEL),
    expectedDate: validateDateNotInPast(expectedDate, DATE_LABEL),
    contactPhone: validateOptionalPhone(contactPhone),
  };
}

/**
 * "Raise Maintenance Ticket" form (inside a Modal), ported from the prototype's openRaiseBranchTicketModal
 * (EquipCare_Updated/hospital-manager/dashboard.js) and external-renter/raise-maintenance.html.
 * Used by the hospital manager (My Hospital Inventory) and by the external renter (an active rental).
 * Calls POST /api/maintenance/tickets with { assetId, issue, description, expectedDate, contactPhone, rentalId }.
 * The server blocks the asset (maintenance REQUIRED) and notifies the Maintenance Team.
 *
 * Props:
 *   asset        -> { assetId, equipmentName, serialNumber } (an AssetResponse, or built from a rental)
 *   locationName -> hospital name shown in the blue box (optional)
 *   rentalId     -> optional; set when a renter raises the ticket for one of their rentals (docs/phase-6-api-contract.md §6)
 *   onSaved(createdTicket), onCancel
 */
function RaiseTicketForm({ asset, locationName, rentalId = null, onSaved, onCancel }) {
  const { user } = useAuth();

  const [issue, setIssue] = useState(TICKET_ISSUE_OPTIONS[0]);
  const [description, setDescription] = useState('');
  const [expectedDate, setExpectedDate] = useState(addDaysToToday(DEFAULT_TICKET_EXPECTED_DAYS));
  // Starts with the user's own phone (cleaned to digits, in case it is an old value).
  const [contactPhone, setContactPhone] = useState(cleanPhoneForEditing(user.phoneNumber));
  const [formErrors, setFormErrors] = useState({});
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  function handlePhoneChange(digits) {
    setContactPhone(digits);
    setFormErrors({ ...formErrors, contactPhone: '' });
  }

  // Shows the phone error as soon as the user leaves the field (empty is fine: it is optional).
  function handlePhoneBlur() {
    setFormErrors({ ...formErrors, contactPhone: validateOptionalPhone(contactPhone) });
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const errors = validateTicketForm(description, expectedDate, contactPhone);
    setFormErrors(errors);
    if (!hasNoErrors(errors)) {
      return;
    }

    try {
      setIsSaving(true);
      const createdTicket = await maintenanceService.createTicket({
        assetId: asset.assetId,
        issue,
        description: description.trim(),
        expectedDate,
        contactPhone: textOrNull(contactPhone),
        rentalId,
      });
      onSaved(createdTicket);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setFormErrors(saveError.fieldErrors);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <AssetSummaryCallout assetId={asset.assetId} equipmentName={asset.equipmentName} serialNumber={asset.serialNumber}
        locationName={locationName} extraText={rentalId ? 'Rental: ' + rentalId : ''} />

      <div className="grid-form-2">
        <FormField label="Issue Category" htmlFor="ticket-issue" required>
          <select id="ticket-issue" value={issue} onChange={(event) => setIssue(event.target.value)}>
            {TICKET_ISSUE_OPTIONS.map((option) => (
              <option key={option} value={option}>{option}</option>
            ))}
          </select>
        </FormField>

        <FormField label={DATE_LABEL} htmlFor="ticket-date" required error={formErrors.expectedDate}>
          <input id="ticket-date" type="date" value={expectedDate} min={getTodayIsoDate()}
            className={getInputClass(formErrors.expectedDate)} onChange={(event) => setExpectedDate(event.target.value)} />
        </FormField>
      </div>

      <FormField label="Contact Phone" htmlFor="ticket-phone" hint="(optional)" helpText={PHONE_HINT} error={formErrors.contactPhone}>
        <PhoneInput id="ticket-phone" name="contactPhone" value={contactPhone}
          onValueChange={handlePhoneChange} onBlur={handlePhoneBlur} className={getInputClass(formErrors.contactPhone)} />
      </FormField>

      <FormField label={DESCRIPTION_LABEL} htmlFor="ticket-description" required error={formErrors.description}>
        <textarea id="ticket-description" rows="3" value={description} maxLength={NOTES_MAX_LENGTH} placeholder="Describe fault symptoms and clinical urgency..."
          className={getInputClass(formErrors.description)} onChange={(event) => setDescription(event.target.value)} />
      </FormField>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Cancel</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>Submit Maintenance Ticket</button>
      </div>
    </form>
  );
}

export default RaiseTicketForm;
