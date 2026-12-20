import { useEffect, useState } from 'react';
import DataTable from '../../components/common/DataTable';
import FilterBar from '../../components/common/FilterBar';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import SanitizationCertificateModal from '../../components/domain/SanitizationCertificateModal';
import { buildCertificateColumns } from './sanitizationColumns';
import * as sanitizationService from '../../services/sanitizationService';
import { useHospitals } from '../../hooks/useHospitals';

const FILTER_FIELDS = [
  { name: 'search', label: 'Search', type: 'search', placeholder: 'Certificate #, Asset ID or Equipment...' },
];

// True when the search text appears in the certificate number, asset id or equipment name.
function certificateMatchesSearch(certificate, searchText) {
  const cleanSearch = searchText.trim().toLowerCase();
  if (cleanSearch === '') {
    return true;
  }
  const searchableText = [certificate.certificateNo, certificate.assetId, certificate.equipmentName].join(' ').toLowerCase();
  return searchableText.includes(cleanSearch);
}

/**
 * Sanitization Certificates Registry ("/sanitization/certificates"), ported from EquipCare_Updated/sanitization-team/certificates.html.
 * Every certificate from GET /api/maintenance/sanitization/certificates, with a printable certificate view.
 */
function SanitizationCertificatesPage() {
  const { hospitalList } = useHospitals();

  const [certificateList, setCertificateList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [filterValues, setFilterValues] = useState({ search: '' });
  const [selectedCertificate, setSelectedCertificate] = useState(null);

  useEffect(() => {
    loadCertificates();
  }, []);

  async function loadCertificates() {
    try {
      setIsLoading(true);
      setLoadError('');
      const certificates = await sanitizationService.getSanitizationCertificates();
      setCertificateList(certificates);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function handleFilterChange(fieldName, newValue) {
    setFilterValues({ ...filterValues, [fieldName]: newValue });
  }

  const filteredCertificates = certificateList.filter((certificate) => certificateMatchesSearch(certificate, filterValues.search));

  const columns = buildCertificateColumns(hospitalList, (certificate) => (
    <button type="button" className="btn btn-secondary btn-xs" onClick={() => setSelectedCertificate(certificate)}>
      View Certificate
    </button>
  ));

  function renderContent() {
    if (isLoading) {
      return <Loader text="Loading certificates..." />;
    }
    if (loadError) {
      return (
        <div className="card-body">
          <ErrorMessage message={loadError} onRetry={loadCertificates} />
        </div>
      );
    }
    return (
      <DataTable columns={columns} rows={filteredCertificates} rowKey="certificateNo" emptyText="No sanitization certificates issued yet." />
    );
  }

  return (
    <>
      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Issued Sanitization Certificates ({filteredCertificates.length})</h2>
        </div>
        <FilterBar fields={FILTER_FIELDS} values={filterValues} onChange={handleFilterChange} />
        {renderContent()}
      </div>

      <SanitizationCertificateModal certificate={selectedCertificate} hospitalList={hospitalList}
        onClose={() => setSelectedCertificate(null)} />
    </>
  );
}

export default SanitizationCertificatesPage;
