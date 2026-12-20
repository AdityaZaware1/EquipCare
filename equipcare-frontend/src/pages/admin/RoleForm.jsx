import { useState } from 'react';
import ErrorMessage from '../../components/common/ErrorMessage';
import FormField from '../../components/common/FormField';
import * as roleService from '../../services/roleService';
import { PERMISSION_GROUPS } from '../../constants/permissions';
import { RECORD_STATUS, RECORD_STATUS_OPTIONS, getStatusLabel } from '../../constants/statuses';
import { MIN_NAME_LENGTH, ROLE_DESCRIPTION_MAX_LENGTH, ROLE_NAME_MAX_LENGTH } from '../../constants/validationRules';
import { validateRequired, validateRequiredText, hasNoErrors, getInputClass } from '../../utils/validators';

function buildInitialValues(role) {
  if (!role) {
    return { roleName: '', description: '', status: RECORD_STATUS.ACTIVE, permissions: [] };
  }
  return {
    roleName: role.roleName,
    description: role.description || '',
    status: role.status,
    permissions: role.permissions || [],
  };
}

function validateRoleForm(formValues) {
  return {
    roleName: validateRequiredText(formValues.roleName, 'Role name', MIN_NAME_LENGTH),
    description: validateRequired(formValues.description, 'Description'),
  };
}

/**
 * Create / edit form for a role (shown inside a Modal on the Roles page).
 *
 * Props:
 *   role     -> the role to edit, or null to create a new one
 *   onSaved  -> called with the saved role after the API call succeeds
 *   onCancel -> called when the user clicks Cancel
 */
function RoleForm({ role, onSaved, onCancel }) {
  const [formValues, setFormValues] = useState(buildInitialValues(role));
  const [formErrors, setFormErrors] = useState({});
  const [errorMessage, setErrorMessage] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  const isEditMode = role !== null;
  // Built-in roles (the 7 roles of the system) must stay ACTIVE.
  const isStatusLocked = isEditMode && role.builtIn;

  function handleInputChange(event) {
    const { name, value } = event.target;
    setFormValues({ ...formValues, [name]: value });
    setFormErrors({ ...formErrors, [name]: '' });
  }

  // Adds or removes one permission code from the list.
  function togglePermission(permission) {
    let newPermissions;
    if (formValues.permissions.includes(permission)) {
      newPermissions = formValues.permissions.filter((item) => item !== permission);
    } else {
      newPermissions = [...formValues.permissions, permission];
    }
    setFormValues({ ...formValues, permissions: newPermissions });
  }

  async function saveRole(roleRequest) {
    if (isEditMode) {
      return roleService.updateRole(role.roleId, roleRequest);
    }
    return roleService.createRole(roleRequest);
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setErrorMessage('');

    const errors = validateRoleForm(formValues);
    setFormErrors(errors);
    if (!hasNoErrors(errors)) {
      return;
    }

    const roleRequest = {
      roleName: formValues.roleName.trim(),
      description: formValues.description.trim(),
      status: formValues.status,
      permissions: formValues.permissions,
    };

    try {
      setIsSaving(true);
      const savedRole = await saveRole(roleRequest);
      onSaved(savedRole);
    } catch (error) {
      setErrorMessage(error.message);
      setFormErrors(error.fieldErrors);
      setIsSaving(false);
    }
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <FormField label="Role Name" htmlFor="role-name" required error={formErrors.roleName}>
        <input id="role-name" type="text" name="roleName" value={formValues.roleName} maxLength={ROLE_NAME_MAX_LENGTH}
          onChange={handleInputChange} className={getInputClass(formErrors.roleName)} />
      </FormField>

      <FormField label="Description" htmlFor="role-description" required error={formErrors.description}>
        <textarea id="role-description" maxLength={ROLE_DESCRIPTION_MAX_LENGTH} name="description" rows="2" value={formValues.description}
          onChange={handleInputChange} className={getInputClass(formErrors.description)} />
      </FormField>

      <FormField
        label="Status"
        htmlFor="role-status"
        hint={isStatusLocked ? '(built-in roles always stay active)' : ''}
        error={formErrors.status}
      >
        <select id="role-status" name="status" value={formValues.status} onChange={handleInputChange} disabled={isStatusLocked}>
          {RECORD_STATUS_OPTIONS.map((status) => (
            <option key={status} value={status}>
              {getStatusLabel(status)}
            </option>
          ))}
        </select>
      </FormField>

      <div className="form-group">
        <label>Permissions</label>
        <div className="roles-permission-groups">
          {PERMISSION_GROUPS.map((group) => (
            <fieldset key={group.title} className="roles-permission-group">
              <legend>{group.title}</legend>
              {group.permissions.map((permission) => (
                <label key={permission} className="checkbox-row">
                  <input
                    type="checkbox"
                    checked={formValues.permissions.includes(permission)}
                    onChange={() => togglePermission(permission)}
                  />
                  <span className="mono">{permission}</span>
                </label>
              ))}
            </fieldset>
          ))}
        </div>
      </div>

      <ErrorMessage message={errorMessage} />

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={isSaving}>
          Cancel
        </button>
        <button type="submit" className="btn btn-primary" disabled={isSaving}>
          Save Role
        </button>
      </div>
    </form>
  );
}

export default RoleForm;
