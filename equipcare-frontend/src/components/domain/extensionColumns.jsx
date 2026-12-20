// Table columns for the extension requests of a rental (ExtensionResponse).
// Shared by the renter's Rental Details page and the hospital Rental History details drawer.

import StatusBadge from '../common/StatusBadge';
import { formatCurrency, formatDate, formatText } from '../../utils/format';

/**
 * renderActions -> optional function(extension) for a last "Action" column (left out when not given)
 */
export function buildExtensionColumns(renderActions) {
  const columns = [
    { key: 'extensionId', label: 'Extension ID', render: (extension) => <strong className="mono">{extension.extensionId}</strong> },
    { key: 'createdAt', label: 'Requested On', render: (extension) => formatDate(extension.createdAt) },
    {
      key: 'dates',
      label: 'End Date (Old → New)',
      render: (extension) => formatDate(extension.previousEndDate) + ' → ' + formatDate(extension.requestedEndDate),
    },
    {
      key: 'added',
      label: 'Added',
      render: (extension) => (
        <span>
          {extension.addedDays} Days
          <div className="small-text muted-text">{formatCurrency(extension.addedCost)}</div>
        </span>
      ),
    },
    { key: 'reason', label: 'Reason', render: (extension) => <span className="small-text">{formatText(extension.reason)}</span> },
    { key: 'status', label: 'Status', render: (extension) => <StatusBadge status={extension.status} /> },
    {
      key: 'decisionNotes',
      label: 'Hospital Decision',
      render: (extension) => <span className="small-text">{formatText(extension.decisionNotes)}</span>,
    },
  ];
  if (renderActions) {
    columns.push({ key: 'actions', label: 'Action', render: renderActions });
  }
  return columns;
}
