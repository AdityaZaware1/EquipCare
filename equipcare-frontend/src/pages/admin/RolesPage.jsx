import { useEffect, useState } from 'react';
import DataTable from '../../components/common/DataTable';
import Modal from '../../components/common/Modal';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import RoleForm from './RoleForm';
import * as roleService from '../../services/roleService';
import { useToast } from '../../hooks/useToast';
import './RolesPage.css';

/**
 * Roles & Permissions ("/admin/roles"), ported from EquipCare_Updated/group-admin/roles.*
 * Lists all roles with their permissions; the admin can create and edit roles.
 */
function RolesPage() {
  const { showToast } = useToast();

  const [roleList, setRoleList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  const [isFormOpen, setIsFormOpen] = useState(false);
  const [roleBeingEdited, setRoleBeingEdited] = useState(null);

  useEffect(() => {
    loadRoles();
  }, []);

  async function loadRoles() {
    try {
      setIsLoading(true);
      setLoadError('');
      const roles = await roleService.getRoles();
      setRoleList(roles);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function openCreateForm() {
    setRoleBeingEdited(null);
    setIsFormOpen(true);
  }

  function openEditForm(role) {
    setRoleBeingEdited(role);
    setIsFormOpen(true);
  }

  function closeForm() {
    setIsFormOpen(false);
  }

  function handleRoleSaved(savedRole) {
    showToast('Role ' + savedRole.roleName + ' saved.');
    closeForm();
    loadRoles();
  }

  const columns = [
    { key: 'roleId', label: 'Role ID', render: (role) => <span className="mono">{role.roleId}</span> },
    {
      key: 'roleName',
      label: 'Role Name',
      render: (role) => (
        <div>
          <strong>{role.roleName}</strong>
          {role.builtIn && <span className="pill pill-slate roles-built-in-tag">Built-in</span>}
        </div>
      ),
    },
    { key: 'description', label: 'Description', render: (role) => <span className="small-text">{role.description}</span> },
    {
      key: 'permissions',
      label: 'Permissions',
      render: (role) => <div className="small-text mono roles-permissions-cell">{(role.permissions || []).join(', ')}</div>,
    },
    { key: 'status', label: 'Status', render: (role) => <StatusBadge status={role.status} /> },
    {
      key: 'actions',
      label: 'Action',
      render: (role) => (
        <div className="table-actions">
          <button type="button" className="btn btn-secondary btn-xs" onClick={() => openEditForm(role)}>
            Edit
          </button>
        </div>
      ),
    },
  ];

  let formTitle = 'Create Role';
  if (roleBeingEdited) {
    formTitle = 'Edit Role ' + roleBeingEdited.roleName;
  }

  return (
    <div className="card">
      <div className="card-header">
        <div>
          <h2 className="card-title">System Roles &amp; Permissions</h2>
          <p className="card-subtitle">Each role decides which pages and actions its users can access.</p>
        </div>
        <button type="button" className="btn btn-primary btn-sm" onClick={openCreateForm}>
          + Create Role
        </button>
      </div>

      <div className="card-body">
        {isLoading && <Loader text="Loading roles..." />}
        <ErrorMessage message={loadError} onRetry={loadRoles} />
        {!isLoading && !loadError && <DataTable columns={columns} rows={roleList} rowKey="roleId" emptyText="No roles yet." />}
      </div>

      <Modal title={formTitle} isOpen={isFormOpen} onClose={closeForm}>
        <RoleForm role={roleBeingEdited} onSaved={handleRoleSaved} onCancel={closeForm} />
      </Modal>
    </div>
  );
}

export default RolesPage;
