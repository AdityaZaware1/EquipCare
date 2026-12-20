import InfoField from '../../components/common/InfoField';
import StatusBadge from '../../components/common/StatusBadge';
import { JOB_TYPES } from '../../constants/logistics';
import { formatDate, formatText } from '../../utils/format';
import { getLocationName } from '../../utils/lookups';

// "Return back to owning hospital" or "Outbound delivery to external renter" (prototype texts).
function getDirectionText(jobType) {
  if (jobType === JOB_TYPES.RETURN_PICKUP) {
    return 'Return back to owning hospital';
  }
  return 'Outbound delivery to external renter';
}

// The rental (and the return, for a pickup) this job belongs to.
function formatReference(job) {
  if (job.returnId) {
    return job.rentalId + ' / ' + job.returnId;
  }
  return formatText(job.rentalId);
}

/**
 * The facts of one rental logistics job: equipment, reference, expected date, pickup and destination.
 * Ported from the top of EquipCare_Updated/logistics-team/view-request.html.
 * Used in the "Assign Dispatch" and "View Request" windows of Rental Deliveries & Pickups.
 *
 * Props:
 *   job          -> a JobResponse
 *   hospitalList -> hospitals, to show the owning hospital's name
 */
function RentalJobSummary({ job, hospitalList }) {
  return (
    <div className="form-stack">
      <div className="callout callout-info">
        <span>
          <strong>{formatText(job.equipmentName)}</strong> (<span className="mono">{job.assetId}</span>) · {getDirectionText(job.jobType)}
        </span>
        <span className="logistics-rental-jobs-badges">
          <StatusBadge status={job.jobType} /> <StatusBadge status={job.status} /> <StatusBadge status={job.priority} />
        </span>
      </div>

      <div className="grid-3">
        <InfoField label="Owning Hospital">{getLocationName(hospitalList, job.hospitalId)}</InfoField>
        <InfoField label="Reference (Rental / Return)"><span className="mono">{formatReference(job)}</span></InfoField>
        <InfoField label="Expected Date">{formatDate(job.expectedDate)}</InfoField>
      </div>

      <div className="grid-2">
        <InfoField label="Pickup Point">{formatText(job.pickupAddress)}</InfoField>
        <InfoField label="Destination Point">{formatText(job.dropAddress)}</InfoField>
      </div>

      {job.notes && <InfoField label="Job Notes">{job.notes}</InfoField>}
    </div>
  );
}

export default RentalJobSummary;
