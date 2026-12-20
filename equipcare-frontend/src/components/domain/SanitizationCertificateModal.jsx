import Modal from '../common/Modal';
import StatusBadge from '../common/StatusBadge';
import CertificateView from './CertificateView';
import { formatDate, formatText } from '../../utils/format';
import { getLocationName } from '../../utils/lookups';

/**
 * Shows one sanitization certificate (SAN-...) in a printable layout.
 * Used by the sanitization dashboard and certificates pages.
 *
 * Usage:
 *   <SanitizationCertificateModal certificate={selectedCertificate} hospitalList={hospitalList}
 *     onClose={() => setSelectedCertificate(null)} />
 *
 * Props:
 *   certificate  -> a SanitizationRecordResponse (null = closed)
 *   hospitalList -> hospitals, to show the hospital name
 *   onClose      -> called when the window is closed
 */
function SanitizationCertificateModal({ certificate, hospitalList, onClose }) {
  if (!certificate) {
    return null;
  }

  let conditionValue = '—';
  if (certificate.assetCondition) {
    conditionValue = <StatusBadge status={certificate.assetCondition} />;
  }

  const fieldList = [
    { label: 'Asset ID', value: <span className="mono">{certificate.assetId}</span> },
    { label: 'Equipment', value: formatText(certificate.equipmentName) },
    { label: 'Serial Number', value: <span className="mono">{formatText(certificate.serialNumber)}</span> },
    { label: 'Hospital', value: getLocationName(hospitalList, certificate.hospitalId) },
    { label: 'Disinfection Protocol', value: formatText(certificate.protocol) },
    { label: 'Equipment Condition', value: conditionValue },
    { label: 'Sanitized On', value: formatDate(certificate.performedAt) },
    { label: 'Linked Request', value: <span className="mono">{formatText(certificate.requestId)}</span> },
  ];

  return (
    <Modal title={'Sanitization Certificate — ' + certificate.certificateNo} isOpen onClose={onClose}>
      <CertificateView heading="Sanitization Certificate" certificateNo={certificate.certificateNo} isValid
        statusText="VERIFIED SANITIZATION CERTIFICATE — equipment certified clean" fieldList={fieldList}
        notes={certificate.notes} notesLabel="Sanitization Verification Notes"
        issuedBy={certificate.performedBy} issuedAt={certificate.performedAt} />
    </Modal>
  );
}

export default SanitizationCertificateModal;
