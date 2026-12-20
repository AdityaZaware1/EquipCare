import { useEffect, useState } from 'react';
import DataTable from '../../components/common/DataTable';
import FilterBar from '../../components/common/FilterBar';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import MaintenanceCertificateModal from '../../components/domain/MaintenanceCertificateModal';
import * as maintenanceService from '../../services/maintenanceService';
import { useHospitals } from '../../hooks/useHospitals';
import { TICKET_STATUSES } from '../../constants/maintenance';
import { formatDate, formatText } from '../../utils/format';
import { getLocationName } from '../../utils/lookups';

const FILTER_FIELDS = [
  { name: 'search', label: 'Search', type: 'search', placeholder: 'Certificate #, Asset ID or Equipment...' },
];

// True when the search text appears in the certificate number, asset id or equipment name.
function ticketMatchesSearch(ticket, searchText) {
  const cleanSearch = searchText.trim().toLowerCase();
  if (cleanSearch === '') {
    return true;
  }
  const searchableText = [ticket.certificateNo, ticket.assetId, ticket.equipmentName].join(' ').toLowerCase();
  return searchableText.includes(cleanSearch);
}

/**
 * Maintenance Certificates ("/maintenance/certificates"), ported from EquipCare_Updated/maintenance-team/certificates.html.
 * Every COMPLETED maintenance ticket has a maintenance certificate number (MCERT-...).
 * "View Certificate" opens a printable certificate. New certificates are issued from the Maintenance Queue ("Certify & Complete").
 */
function MaintenanceCertificatesPage() {
  const { hospitalList } = useHospitals();

  const [ticketList, setTicketList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [filterValues, setFilterValues] = useState({ search: '' });
  const [selectedTicket, setSelectedTicket] = useState(null);

  useEffect(() => {
    loadCertificates();
  }, []);

  async function loadCertificates() {
    try {
      setIsLoading(true);
      setLoadError('');
      const completedTickets = await maintenanceService.getTickets({ status: TICKET_STATUSES.COMPLETED });
      setTicketList(completedTickets);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function handleFilterChange(fieldName, newValue) {
    setFilterValues({ ...filterValues, [fieldName]: newValue });
  }

  const filteredTickets = ticketList.filter((ticket) => ticketMatchesSearch(ticket, filterValues.search));

  const columns = [
    { key: 'certificateNo', label: 'Certificate #', render: (ticket) => <strong className="mono">{formatText(ticket.certificateNo)}</strong> },
    {
      key: 'equipment',
      label: 'Equipment',
      render: (ticket) => (
        <>
          {formatText(ticket.equipmentName)} <span className="mono small-text muted-text">({ticket.assetId})</span>
        </>
      ),
    },
    { key: 'hospital', label: 'Owning Hospital', render: (ticket) => getLocationName(hospitalList, ticket.hospitalId) },
    { key: 'certifiedCondition', label: 'Condition', render: (ticket) => <StatusBadge status={ticket.certifiedCondition} /> },
    { key: 'ticketId', label: 'Ticket', render: (ticket) => <span className="mono small-text">{ticket.ticketId}</span> },
    { key: 'completedAt', label: 'Certified On', render: (ticket) => formatDate(ticket.completedAt) },
    { key: 'assignedTechnicianId', label: 'Certified By', render: (ticket) => formatText(ticket.assignedTechnicianId) },
    {
      key: 'actions',
      label: 'Action',
      render: (ticket) => (
        <button type="button" className="btn btn-secondary btn-xs" onClick={() => setSelectedTicket(ticket)}>View Certificate</button>
      ),
    },
  ];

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
    return <DataTable columns={columns} rows={filteredTickets} rowKey="ticketId" emptyText="No maintenance certificates issued yet." />;
  }

  return (
    <>
      <div className="callout callout-teal">
        <span>
          <strong>Biomedical Maintenance Certification:</strong> A Maintenance Certificate is issued for each ticket completed
          with &ldquo;Certify &amp; Complete&rdquo; in the Maintenance Queue. Open a certificate to view or print it.
        </span>
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Equipment Maintenance Certificates ({filteredTickets.length})</h2>
        </div>
        <FilterBar fields={FILTER_FIELDS} values={filterValues} onChange={handleFilterChange} />
        {renderContent()}
      </div>

      <MaintenanceCertificateModal ticket={selectedTicket} hospitalList={hospitalList} onClose={() => setSelectedTicket(null)} />
    </>
  );
}

export default MaintenanceCertificatesPage;
