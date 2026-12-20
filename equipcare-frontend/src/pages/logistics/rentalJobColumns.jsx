// Table columns for rental logistics jobs (JobResponse). Shared by Rental Deliveries & Pickups and the dashboard.
// Ported from the table of EquipCare_Updated/logistics-team/scheduled-deliveries.html.

import StatusBadge from '../../components/common/StatusBadge';
import { formatDate, formatText } from '../../utils/format';

// The driver of an assigned job (the job carries a "delivery" summary once a driver is assigned).
function renderDriver(job) {
  if (!job.delivery) {
    return <span className="muted-text">Unassigned</span>;
  }
  return (
    <span>
      {formatText(job.delivery.driverName)}
      <div className="mono small-text muted-text">{formatText(job.delivery.vehicleNumber)}</div>
    </span>
  );
}

/**
 * renderActions -> function(job) that returns the buttons of the last column
 */
export function buildRentalJobColumns(renderActions) {
  return [
    {
      key: 'jobId',
      label: 'Job ID',
      render: (job) => (
        <span>
          <strong className="mono">{job.jobId}</strong>
          <div className="small-text muted-text mono">{formatText(job.rentalId)}</div>
        </span>
      ),
    },
    { key: 'jobType', label: 'Type', render: (job) => <StatusBadge status={job.jobType} /> },
    { key: 'priority', label: 'Priority', render: (job) => <StatusBadge status={job.priority} /> },
    {
      key: 'equipment',
      label: 'Equipment',
      render: (job) => (
        <span>
          <strong>{formatText(job.equipmentName)}</strong>
          <div className="mono small-text muted-text">{job.assetId}</div>
        </span>
      ),
    },
    {
      key: 'route',
      label: 'Route (Pickup → Destination)',
      render: (job) => (
        <span className="small-text">
          {formatText(job.pickupAddress)} → <strong>{formatText(job.dropAddress)}</strong>
        </span>
      ),
    },
    { key: 'expectedDate', label: 'Expected Date', render: (job) => formatDate(job.expectedDate) },
    { key: 'driver', label: 'Assigned Driver', render: renderDriver },
    { key: 'status', label: 'Status', render: (job) => <StatusBadge status={job.status} /> },
    { key: 'actions', label: 'Action', render: renderActions },
  ];
}
