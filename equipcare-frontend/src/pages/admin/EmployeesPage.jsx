import { useEffect, useState } from 'react';
import DataTable from '../../components/common/DataTable';
import Modal from '../../components/common/Modal';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import EmployeeForm from './EmployeeForm';
import * as userService from '../../services/userService';
import * as roleService from '../../services/roleService';
import * as hospitalService from '../../services/hospitalService';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import { getToggledStatus, getToggleStatusLabel, getStatusLabel } from '../../constants/statuses';
import { TOAST_TYPES } from '../../constants/uiSettings';
import { getRoleName, getHospitalName } from '../../utils/lookups';
import { formatPhone } from '../../utils/format';

/**
 * Employees & Access ("/admin/employees"), ported from EquipCare_Updated/group-admin/employees.*
 * Lists internal staff; the admin can create, edit, activate and deactivate employees.
 * Roles and hospitals are loaded too, to show names instead of ids and to fill the form dropdowns.
 */
function EmployeesPage() {
  const { user: currentUser } = useAuth();
  const { showToast } = useToast();

  const [employeeList, setEmployeeList] = useState([]);
  const [roleList, setRoleList] = useState([]);
  const [hospitalList, setHospitalList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  const [isFormOpen, setIsFormOpen] = useState(false);
  const [employeeBeingEdited, setEmployeeBeingEdited] = useState(null);

  useEffect(() => {
    loadPageData();
  }, []);

  // Loads employees, roles and hospitals at the same time.
  async function loadPageData() {
    try {
      setIsLoading(true);
      setLoadError('');
      const [employees, roles, hospitals] = await Promise.all([
        userService.getUsers(),
        roleService.getRoles(),
        hospitalService.getHospitals(),
      ]);
      setEmployeeList(employees);
      setRoleList(roles);
      setHospitalList(hospitals);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function openCreateForm() {
    setEmployeeBeingEdited(null);
    setIsFormOpen(true);
  }

  function openEditForm(employee) {
    setEmployeeBeingEdited(employee);
    setIsFormOpen(true);
  }

  function closeForm() {
    setIsFormOpen(false);
  }

  function handleEmployeeSaved(savedEmployee) {
    if (employeeBeingEdited) {
      showToast('Updated ' + savedEmployee.fullName);
    } else {
      showToast('Created employee ' + savedEmployee.userId);
    }
    closeForm();
    loadPageData();
  }

  async function handleToggleStatus(employee) {
    const newStatus = getToggledStatus(employee.status);
    try {
      await userService.setUserStatus(employee.userId, newStatus);
      showToast(employee.fullName + ' set to ' + getStatusLabel(newStatus) + '.');
      loadPageData();
    } catch (error) {
      showToast(error.message, TOAST_TYPES.ERROR);
    }
  }

  function renderActions(employee) {
    // The backend does not allow admins to deactivate themselves, so we hide that button.
    const isOwnAccount = employee.userId === currentUser.userId;
    return (
      <div className="table-actions">
        <button type="button" className="btn btn-secondary btn-xs" onClick={() => openEditForm(employee)}>
          Edit
        </button>
        {!isOwnAccount && (
          <button type="button" className="btn btn-secondary btn-xs" onClick={() => handleToggleStatus(employee)}>
            {getToggleStatusLabel(employee.status)}
          </button>
        )}
      </div>
    );
  }

  const columns = [
    { key: 'userId', label: 'ID', render: (employee) => <span className="mono">{employee.userId}</span> },
    { key: 'fullName', label: 'Full Name', render: (employee) => <strong>{employee.fullName}</strong> },
    { key: 'email', label: 'Email' },
    { key: 'phoneNumber', label: 'Phone', render: (employee) => formatPhone(employee.phoneNumber) },
    { key: 'roleId', label: 'Role', render: (employee) => getRoleName(roleList, employee.roleId) },
    {
      key: 'hospitalId',
      label: 'Assigned Hospital',
      render: (employee) => {
        if (!employee.hospitalId) {
          return <span className="muted-text">Central Organization</span>;
        }
        return getHospitalName(hospitalList, employee.hospitalId);
      },
    },
    { key: 'status', label: 'Status', render: (employee) => <StatusBadge status={employee.status} /> },
    { key: 'actions', label: 'Action', render: renderActions },
  ];

  let formTitle = 'Create Internal Employee';
  if (employeeBeingEdited) {
    formTitle = 'Edit ' + employeeBeingEdited.fullName;
  }

  return (
    <div className="card">
      <div className="card-header">
        <div>
          <h2 className="card-title">Internal Employees &amp; Branch Mapping</h2>
          <p className="card-subtitle">
            Central staff have no hospital assigned. External renters register via the public rental portal.
          </p>
        </div>
        <button type="button" className="btn btn-primary btn-sm" onClick={openCreateForm} disabled={isLoading}>
          + Create Employee
        </button>
      </div>

      <div className="card-body">
        {isLoading && <Loader text="Loading employees..." />}
        <ErrorMessage message={loadError} onRetry={loadPageData} />
        {!isLoading && !loadError && (
          <DataTable columns={columns} rows={employeeList} rowKey="userId" emptyText="No employees yet." />
        )}
      </div>

      <Modal title={formTitle} isOpen={isFormOpen} onClose={closeForm}>
        <EmployeeForm
          employee={employeeBeingEdited}
          roleList={roleList}
          hospitalList={hospitalList}
          onSaved={handleEmployeeSaved}
          onCancel={closeForm}
        />
      </Modal>
    </div>
  );
}

export default EmployeesPage;
