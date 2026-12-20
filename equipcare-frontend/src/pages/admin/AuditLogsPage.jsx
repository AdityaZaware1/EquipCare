import { useEffect, useState } from 'react';
import DataTable from '../../components/common/DataTable';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import * as auditService from '../../services/auditService';
import * as userService from '../../services/userService';
import { getRoleLabel } from '../../constants/roles';
import { formatDateTime } from '../../utils/format';
import { getUniqueValues, getUserName } from '../../utils/lookups';
import './AuditLogsPage.css';

const NO_FILTERS = { action: '', entityType: '' };

/**
 * Audit Trail ("/admin/audit-logs"), ported from EquipCare_Updated/group-admin/audit-logs.*
 * Shows every recorded change (newest first). The admin can filter by action and entity type.
 */
function AuditLogsPage() {
  const [auditLogList, setAuditLogList] = useState([]);
  const [userList, setUserList] = useState([]);
  // Filter dropdown choices, taken from the first (unfiltered) load.
  const [actionOptions, setActionOptions] = useState([]);
  const [entityTypeOptions, setEntityTypeOptions] = useState([]);

  const [filters, setFilters] = useState(NO_FILTERS);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  // First load: all logs + users (to show names instead of ids).
  useEffect(() => {
    loadFirstTime();
  }, []);

  async function loadFirstTime() {
    try {
      setIsLoading(true);
      setLoadError('');
      const [auditLogs, users] = await Promise.all([auditService.getAuditLogs(), userService.getUsers(true)]);
      setAuditLogList(auditLogs);
      setUserList(users);
      setActionOptions(getUniqueValues(auditLogs, 'action'));
      setEntityTypeOptions(getUniqueValues(auditLogs, 'entityType'));
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  // Loads the logs again with the chosen filters (the backend does the filtering).
  async function loadFilteredLogs(newFilters) {
    try {
      setIsLoading(true);
      setLoadError('');
      const auditLogs = await auditService.getAuditLogs(newFilters);
      setAuditLogList(auditLogs);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  function handleFilterChange(event) {
    const { name, value } = event.target;
    const newFilters = { ...filters, [name]: value };
    setFilters(newFilters);
    loadFilteredLogs(newFilters);
  }

  function clearFilters() {
    setFilters(NO_FILTERS);
    loadFilteredLogs(NO_FILTERS);
  }

  const columns = [
    { key: 'auditId', label: 'Audit ID', render: (log) => <span className="mono">{log.auditId}</span> },
    { key: 'createdAt', label: 'Timestamp', render: (log) => <span className="mono small-text">{formatDateTime(log.createdAt)}</span> },
    {
      key: 'actorId',
      label: 'Actor',
      render: (log) => (
        <div>
          {getUserName(userList, log.actorId)}
          <div className="small-text muted-text">{getRoleLabel(log.actorRole)}</div>
        </div>
      ),
    },
    { key: 'action', label: 'Action', render: (log) => <span className="pill pill-navy">{log.action}</span> },
    {
      key: 'entity',
      label: 'Entity',
      render: (log) => (
        <span className="mono small-text">
          {log.entityType} {log.entityId}
        </span>
      ),
    },
    { key: 'summary', label: 'Summary', render: (log) => <div className="small-text audit-logs-summary">{log.summary}</div> },
    { key: 'sourceService', label: 'Source', render: (log) => <span className="small-text muted-text">{log.sourceService}</span> },
  ];

  return (
    <div className="card">
      <div className="card-header">
        <div>
          <h2 className="card-title">System Audit Log</h2>
          <p className="card-subtitle">{auditLogList.length} recorded governance &amp; operational events</p>
        </div>
      </div>

      <div className="card-body form-stack">
        <div className="filter-bar">
          <div className="filter-field">
            <label htmlFor="audit-filter-action">Action</label>
            <select id="audit-filter-action" name="action" value={filters.action} onChange={handleFilterChange}>
              <option value="">All actions</option>
              {actionOptions.map((action) => (
                <option key={action} value={action}>
                  {action}
                </option>
              ))}
            </select>
          </div>
          <div className="filter-field">
            <label htmlFor="audit-filter-entity">Entity Type</label>
            <select id="audit-filter-entity" name="entityType" value={filters.entityType} onChange={handleFilterChange}>
              <option value="">All entity types</option>
              {entityTypeOptions.map((entityType) => (
                <option key={entityType} value={entityType}>
                  {entityType}
                </option>
              ))}
            </select>
          </div>
          <div className="audit-logs-filter-actions">
            <button type="button" className="btn btn-secondary btn-sm" onClick={clearFilters}>
              Clear Filters
            </button>
          </div>
        </div>

        {isLoading && <Loader text="Loading audit logs..." />}
        <ErrorMessage message={loadError} onRetry={loadFirstTime} />
        {!isLoading && !loadError && (
          <DataTable columns={columns} rows={auditLogList} rowKey="auditId" emptyText="No audit events recorded yet." />
        )}
      </div>
    </div>
  );
}

export default AuditLogsPage;
