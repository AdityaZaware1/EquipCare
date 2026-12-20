import { useEffect, useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import Loader from '../../components/common/Loader';
import RentalJobSummary from './RentalJobSummary';
import * as logisticsJobService from '../../services/logisticsJobService';
import * as personnelService from '../../services/personnelService';
import {
  DEFAULT_ARRIVAL_OFFSET_DAYS,
  DEFAULT_ARRIVAL_TIME,
  DEFAULT_HANDLING_NOTES,
  PERSONNEL_STATUSES,
} from '../../constants/logistics';
import { getStatusLabel } from '../../constants/statuses';
import { addDaysToToday } from '../../utils/format';
import { textOrNull } from '../../utils/formValues';
import { findById } from '../../utils/lookups';
import { getInputClass, hasNoErrors, validateRequired } from '../../utils/validators';
import { NOTES_MAX_LENGTH, VEHICLE_NUMBER_MAX_LENGTH } from '../../constants/validationRules';

const DRIVER_LABEL = 'Delivery Person';
const ARRIVAL_LABEL = 'Expected Arrival';

// The arrival time cannot be in the past. "YYYY-MM-DDTHH:mm" texts are turned into dates to compare them.
function validateArrivalTime(expectedArrivalAt) {
  const requiredError = validateRequired(expectedArrivalAt, ARRIVAL_LABEL);
  if (requiredError) {
    return requiredError;
  }
  if (new Date(expectedArrivalAt) < new Date()) {
    return ARRIVAL_LABEL + ' cannot be in the past.';
  }
  return '';
}

function validateAssignForm(personnelId, expectedArrivalAt) {
  return {
    personnelId: validateRequired(personnelId, DRIVER_LABEL),
    expectedArrivalAt: validateArrivalTime(expectedArrivalAt),
  };
}

// Dropdown text: "Ravi Kumar — MH12EF3456 (Busy)". Only AVAILABLE drivers can be picked (the server checks again).
function getDriverOptionLabel(person) {
  return person.fullName + ' — ' + person.vehicleNumber + ' (' + getStatusLabel(person.status) + ')';
}

/**
 * "Assign Delivery Personnel & Dispatch" form (inside a Modal on Rental Deliveries & Pickups).
 * Ported from EquipCare_Updated/logistics-team/view-request.html.
 * Calls POST /api/logistics/jobs/{jobId}/assign with { personnelId, vehicleNumber, expectedArrivalAt, notes }.
 * The server creates the delivery (stage Packed), makes the OTP and sends it ONLY to the receiver.
 *
 * Props:
 *   job          -> the JobResponse (PENDING_ASSIGNMENT)
 *   hospitalList -> hospitals, for the summary
 *   onSaved      -> called with the new DeliveryResponse
 *   onCancel     -> called when the user clicks "Back"
 */
function AssignJobForm({ job, hospitalList, onSaved, onCancel }) {
  const [personnelList, setPersonnelList] = useState([]);
  const [isLoadingPersonnel, setIsLoadingPersonnel] = useState(true);
  const [personnelError, setPersonnelError] = useState('');

  const [personnelId, setPersonnelId] = useState('');
  const [vehicleNumber, setVehicleNumber] = useState('');
  const [expectedArrivalAt, setExpectedArrivalAt] = useState(addDaysToToday(DEFAULT_ARRIVAL_OFFSET_DAYS) + 'T' + DEFAULT_ARRIVAL_TIME);
  const [notes, setNotes] = useState(DEFAULT_HANDLING_NOTES);
  const [formErrors, setFormErrors] = useState({});
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  useEffect(() => {
    loadPersonnel();
  }, []);

  async function loadPersonnel() {
    try {
      setIsLoadingPersonnel(true);
      setPersonnelError('');
      const people = await personnelService.getPersonnel();
      setPersonnelList(people);
    } catch (error) {
      setPersonnelError(error.message);
    } finally {
      setIsLoadingPersonnel(false);
    }
  }

  // Picking a driver fills in their vehicle (it can still be changed).
  function handleDriverChange(event) {
    const chosenId = event.target.value;
    setPersonnelId(chosenId);
    const chosenPerson = findById(personnelList, 'personnelId', chosenId);
    if (chosenPerson) {
      setVehicleNumber(chosenPerson.vehicleNumber || '');
    }
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const errors = validateAssignForm(personnelId, expectedArrivalAt);
    setFormErrors(errors);
    if (!hasNoErrors(errors)) {
      return;
    }

    try {
      setIsSaving(true);
      const delivery = await logisticsJobService.assignJob(job.jobId, {
        personnelId,
        vehicleNumber: textOrNull(vehicleNumber),
        expectedArrivalAt,
        notes: textOrNull(notes),
      });
      onSaved(delivery);
    } catch (saveError) {
      setErrorMessage(saveError.message);
      setFormErrors(saveError.fieldErrors);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <RentalJobSummary job={job} hospitalList={hospitalList} />

      {isLoadingPersonnel && <Loader text="Loading delivery personnel..." />}
      <ErrorMessage message={personnelError} onRetry={loadPersonnel} />

      <div className="grid-form-3">
        <FormField label={DRIVER_LABEL} htmlFor="assign-driver" required error={formErrors.personnelId}>
          <select id="assign-driver" value={personnelId} onChange={handleDriverChange} className={getInputClass(formErrors.personnelId)}>
            <option value="">Select Delivery Person</option>
            {personnelList.map((person) => (
              <option key={person.personnelId} value={person.personnelId} disabled={person.status !== PERSONNEL_STATUSES.AVAILABLE}>
                {getDriverOptionLabel(person)}
              </option>
            ))}
          </select>
        </FormField>

        <FormField label="Vehicle Assignment" htmlFor="assign-vehicle" hint="(default: driver's vehicle)" error={formErrors.vehicleNumber}>
          <input id="assign-vehicle" type="text" value={vehicleNumber} maxLength={VEHICLE_NUMBER_MAX_LENGTH} placeholder="e.g., MH12EF3456"
            onChange={(event) => setVehicleNumber(event.target.value)} className={getInputClass(formErrors.vehicleNumber)} />
        </FormField>

        <FormField label={ARRIVAL_LABEL} htmlFor="assign-arrival" required error={formErrors.expectedArrivalAt}>
          <input id="assign-arrival" type="datetime-local" value={expectedArrivalAt}
            onChange={(event) => setExpectedArrivalAt(event.target.value)} className={getInputClass(formErrors.expectedArrivalAt)} />
        </FormField>
      </div>

      <FormField label="Special Handling Notes" htmlFor="assign-notes" hint="(optional)">
        <textarea id="assign-notes" maxLength={NOTES_MAX_LENGTH} rows="3" value={notes} onChange={(event) => setNotes(event.target.value)} />
      </FormField>

      <div className="callout callout-teal">
        <span>
          Assigning creates the delivery and sends a 6-digit handover OTP <strong>to the receiver only</strong>. At the
          destination, ask the receiver for the OTP and enter it on &ldquo;Active Dispatches &amp; OTP&rdquo;.
        </span>
      </div>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>Back</button>
        <button type="submit" className="btn btn-primary" disabled={isSaving || isLoadingPersonnel}>Assign &amp; Dispatch Shipment</button>
      </div>
    </form>
  );
}

export default AssignJobForm;
