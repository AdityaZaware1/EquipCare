import { useEffect, useState } from 'react';
import DataTable from '../../components/common/DataTable';
import Modal from '../../components/common/Modal';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import HospitalForm from './HospitalForm';
import * as hospitalService from '../../services/hospitalService';
import { useToast } from '../../hooks/useToast';
import { getToggledStatus, getToggleStatusLabel, getStatusLabel } from '../../constants/statuses';
import { TOAST_TYPES } from '../../constants/uiSettings';
import { formatPhone } from '../../utils/format';
import './HospitalsPage.css';

/**
 * Hospital Branches ("/admin/hospitals"), ported from EquipCare_Updated/group-admin/hospitals.*
 * Lists all hospitals; the admin can create, edit, activate and deactivate them.
 */
function HospitalsPage() {
  const { showToast } = useToast();

  const [hospitalList, setHospitalList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  // Modal state: is it open, and which hospital is being edited (null = creating a new one).
  const [isFormOpen, setIsFormOpen] = useState(false);
  const [hospitalBeingEdited, setHospitalBeingEdited] = useState(null);

  useEffect(() => {
    loadHospitals();
  }, []);

  async function loadHospitals() {
    try {
      setIsLoading(true);
      setLoadError('');
      const hospitals = await hospitalService.getHospitals();
      setHospitalList(hospitals);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function openCreateForm() {
    setHospitalBeingEdited(null);
    setIsFormOpen(true);
  }

  function openEditForm(hospital) {
    setHospitalBeingEdited(hospital);
    setIsFormOpen(true);
  }

  function closeForm() {
    setIsFormOpen(false);
  }

  function handleHospitalSaved(savedHospital) {
    if (hospitalBeingEdited) {
      showToast('Updated ' + savedHospital.hospitalName);
    } else {
      showToast('Created ' + savedHospital.hospitalId);
    }
    closeForm();
    loadHospitals();
  }

  async function handleToggleStatus(hospital) {
    const newStatus = getToggledStatus(hospital.status);
    try {
      await hospitalService.setHospitalStatus(hospital.hospitalId, newStatus);
      showToast(hospital.hospitalCode + ' set to ' + getStatusLabel(newStatus));
      loadHospitals();
    } catch (error) {
      showToast(error.message, TOAST_TYPES.ERROR);
    }
  }

  const columns = [
    { key: 'hospitalId', label: 'ID', render: (hospital) => <span className="mono">{hospital.hospitalId}</span> },
    { key: 'hospitalCode', label: 'Code', render: (hospital) => <strong className="mono">{hospital.hospitalCode}</strong> },
    {
      key: 'hospitalName',
      label: 'Hospital Name',
      render: (hospital) => (
        <div>
          <strong>{hospital.hospitalName}</strong>
          <div className="small-text muted-text">{hospital.address}</div>
        </div>
      ),
    },
    { key: 'city', label: 'City / State', render: (hospital) => hospital.city + ', ' + hospital.state },
    {
      key: 'contact',
      label: 'Contact',
      render: (hospital) => (
        <div className="small-text">
          {formatPhone(hospital.contactPhone)}
          <div>{hospital.email}</div>
        </div>
      ),
    },
    { key: 'status', label: 'Status', render: (hospital) => <StatusBadge status={hospital.status} /> },
    {
      key: 'actions',
      label: 'Actions',
      render: (hospital) => (
        <div className="table-actions">
          <button type="button" className="btn btn-secondary btn-xs" onClick={() => openEditForm(hospital)}>
            Edit
          </button>
          <button type="button" className="btn btn-secondary btn-xs" onClick={() => handleToggleStatus(hospital)}>
            {getToggleStatusLabel(hospital.status)}
          </button>
        </div>
      ),
    },
  ];

  let formTitle = 'Create Hospital Branch';
  if (hospitalBeingEdited) {
    formTitle = 'Edit ' + hospitalBeingEdited.hospitalName;
  }

  return (
    <div className="card">
      <div className="card-header">
        <div>
          <h2 className="card-title">Hospital Branches</h2>
          <p className="card-subtitle">All hospital branches of the organization, with contact details and status.</p>
        </div>
        <button type="button" className="btn btn-primary btn-sm" onClick={openCreateForm}>
          + Create Hospital Branch
        </button>
      </div>

      <div className="card-body">
        {isLoading && <Loader text="Loading hospitals..." />}
        <ErrorMessage message={loadError} onRetry={loadHospitals} />
        {!isLoading && !loadError && (
          <DataTable columns={columns} rows={hospitalList} rowKey="hospitalId" emptyText="No hospital branches yet." />
        )}
      </div>

      <Modal title={formTitle} isOpen={isFormOpen} onClose={closeForm}>
        <HospitalForm hospital={hospitalBeingEdited} onSaved={handleHospitalSaved} onCancel={closeForm} />
      </Modal>
    </div>
  );
}

export default HospitalsPage;
