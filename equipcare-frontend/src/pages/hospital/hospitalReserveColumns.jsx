// Table columns for a hospital's reserve rules.
// Shared by the Emergency Reserves page and the Hospital Dashboard, so both tables look the same.

import StatusBadge from '../../components/common/StatusBadge';
import ReserveComplianceBadge from '../../components/domain/ReserveComplianceBadge';

export function buildHospitalReserveColumns() {
  return [
    { key: 'reserveId', label: 'Reserve ID', render: (reserve) => <span className="mono">{reserve.reserveId}</span> },
    { key: 'categoryName', label: 'Category' },
    { key: 'modelScope', label: 'Model Scope', render: (reserve) => reserve.equipmentName || 'All Models' },
    { key: 'minimumQuantity', label: 'Min Qty' },
    { key: 'reservePercentage', label: 'Reserve %', render: (reserve) => reserve.reservePercentage + '%' },
    {
      key: 'compliance',
      label: 'Compliance',
      render: (reserve) => <ReserveComplianceBadge reserve={reserve} okText="Compliant" belowText="Below" />,
    },
    { key: 'criticality', label: 'Criticality', render: (reserve) => <StatusBadge status={reserve.criticality} /> },
    { key: 'status', label: 'Status', render: (reserve) => <StatusBadge status={reserve.status} /> },
  ];
}
