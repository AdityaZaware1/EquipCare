import KeyValue from '../common/KeyValue';
import { formatDateTime, formatText } from '../../utils/format';
import './CertificateView.css';

// Name printed at the top of every certificate.
const ISSUER_NAME = 'EquipCare Central Organization';

/**
 * A printable certificate (maintenance certificate or sanitization certificate).
 * Ported from the prototype's certificate modal (EquipCare_Updated/shared/rental-ui.js -> openEquipmentCertificateModal),
 * but it only shows data from the API. Put it inside a <Modal>.
 * The Print button calls window.print(); the print CSS (CertificateView.css) hides the rest of the page.
 *
 * Usage:
 *   <CertificateView heading="Maintenance Certificate" certificateNo="MCERT-000001" isValid
 *     fieldList={[{ label: 'Asset ID', value: 'EQ-VNT-000001' }]} notes="..." issuedBy="EMP-010" issuedAt="2026-12-18T10:15:30" />
 *
 * Props:
 *   heading       -> "Maintenance Certificate" or "Sanitization Certificate"
 *   certificateNo -> the number issued by the server (shown big)
 *   isValid       -> true = green "VERIFIED" banner, false = amber "PENDING" banner
 *   statusText    -> text in the banner, for example "VERIFIED SANITIZATION CERTIFICATE"
 *   fieldList     -> list of { label, value } shown as label/value boxes (value may be text or a component)
 *   notes         -> work notes (optional)
 *   notesLabel    -> title above the notes (default "Work Notes")
 *   issuedBy      -> who did the work (user id)
 *   issuedAt      -> date-time of the work
 */
function CertificateView({ heading, certificateNo, isValid, statusText, fieldList, notes, notesLabel = 'Work Notes', issuedBy, issuedAt }) {
  const bannerClass = isValid ? 'callout callout-teal' : 'callout callout-warn';

  return (
    <div className="certificate-view">
      <div className="certificate-view-header">
        <div>
          <div className="certificate-view-issuer">{ISSUER_NAME}</div>
          <h2 className="certificate-view-heading">{heading}</h2>
        </div>
        <div className="certificate-view-number mono">{formatText(certificateNo)}</div>
      </div>

      <div className={bannerClass}>
        <strong>{statusText}</strong>
      </div>

      <div className="kv-grid">
        {fieldList.map((field) => (
          <KeyValue key={field.label} label={field.label}>{field.value}</KeyValue>
        ))}
      </div>

      <div className="info-field">
        <div className="info-field-label">{notesLabel}</div>
        <div className="certificate-view-notes">{formatText(notes)}</div>
      </div>

      <div className="certificate-view-footer">
        <div>
          <div className="certificate-view-signature-line"></div>
          <div className="small-text muted-text">Certified by {formatText(issuedBy)}</div>
        </div>
        <div className="small-text muted-text">Issued {formatDateTime(issuedAt)}</div>
      </div>

      <div className="form-actions certificate-view-actions">
        <button type="button" className="btn btn-primary" onClick={() => window.print()}>
          Print Certificate
        </button>
      </div>
    </div>
  );
}

export default CertificateView;
