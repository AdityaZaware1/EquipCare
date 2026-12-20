// Table columns shared by the sanitization dashboard, queue and certificates pages.

import StatusBadge from '../../components/common/StatusBadge';
import { formatDate, formatText } from '../../utils/format';
import { getLocationCode } from '../../utils/lookups';

// Shows "Infusion Pump (EQ-INF-000003)".
function renderEquipmentCell(row) {
  return (
    <>
      <strong>{formatText(row.equipmentName)}</strong> <span className="mono small-text muted-text">({row.assetId})</span>
    </>
  );
}

/**
 * Open sanitization requests (SanitizationRequestResponse rows).
 * renderActions -> function(request) that returns the buttons of the last column
 */
export function buildRequestColumns(hospitalList, renderActions) {
  return [
    { key: 'requestId', label: 'Request ID', render: (request) => <strong className="mono">{request.requestId}</strong> },
    { key: 'equipment', label: 'Equipment', render: renderEquipmentCell },
    { key: 'hospital', label: 'Hospital', render: (request) => getLocationCode(hospitalList, request.hospitalId) },
    {
      key: 'source',
      label: 'Raised By',
      render: (request) => (
        <>
          <StatusBadge status={request.source} />
          <div className="small-text muted-text">{formatText(request.raisedByUserId)}</div>
        </>
      ),
    },
    { key: 'preferredDate', label: 'Preferred Date', render: (request) => formatDate(request.preferredDate) },
    {
      key: 'reason',
      label: 'Reason & Notes',
      render: (request) => (
        <span className="small-text">
          <strong>{formatText(request.reason)}</strong>
          <div className="muted-text">{formatText(request.notes)}</div>
        </span>
      ),
    },
    { key: 'status', label: 'Status', render: (request) => <StatusBadge status={request.status} /> },
    { key: 'actions', label: 'Action', render: renderActions },
  ];
}

/**
 * Assets waiting for sanitization (AssetResponse rows).
 * renderActions -> function(asset) that returns the buttons of the last column
 */
export function buildPendingAssetColumns(hospitalList, renderActions) {
  return [
    { key: 'assetId', label: 'Asset ID', render: (asset) => <strong className="mono">{asset.assetId}</strong> },
    { key: 'equipmentName', label: 'Equipment' },
    { key: 'hospital', label: 'Hospital', render: (asset) => getLocationCode(hospitalList, asset.currentHospitalId) },
    { key: 'poolType', label: 'Pool', render: (asset) => <StatusBadge status={asset.poolType} /> },
    { key: 'operationalStatus', label: 'Op Status', render: (asset) => <StatusBadge status={asset.operationalStatus} /> },
    { key: 'sanitizationStatus', label: 'Sanitization', render: (asset) => <StatusBadge status={asset.sanitizationStatus} /> },
    { key: 'actions', label: 'Action', render: renderActions },
  ];
}

/**
 * Sanitization certificates (SanitizationRecordResponse rows).
 * renderActions -> function(certificate) that returns the buttons of the last column
 */
export function buildCertificateColumns(hospitalList, renderActions) {
  return [
    { key: 'certificateNo', label: 'Certificate #', render: (certificate) => <strong className="mono">{certificate.certificateNo}</strong> },
    { key: 'equipment', label: 'Equipment', render: renderEquipmentCell },
    { key: 'hospital', label: 'Hospital', render: (certificate) => getLocationCode(hospitalList, certificate.hospitalId) },
    { key: 'performedAt', label: 'Sanitized Date', render: (certificate) => formatDate(certificate.performedAt) },
    { key: 'protocol', label: 'Protocol', render: (certificate) => <span className="small-text">{formatText(certificate.protocol)}</span> },
    { key: 'performedBy', label: 'Performed By', render: (certificate) => formatText(certificate.performedBy) },
    {
      key: 'assetCondition',
      label: 'Condition',
      render: (certificate) => (certificate.assetCondition ? <StatusBadge status={certificate.assetCondition} /> : '—'),
    },
    { key: 'actions', label: 'Action', render: renderActions },
  ];
}
