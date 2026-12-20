import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import StatCard from '../../components/common/StatCard';
import StatusBadge from '../../components/common/StatusBadge';
import DataTable from '../../components/common/DataTable';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import ScheduledJobsCard from './ScheduledJobsCard';
import * as hospitalService from '../../services/hospitalService';
import * as roleService from '../../services/roleService';
import * as userService from '../../services/userService';
import * as auditService from '../../services/auditService';
import { RECORD_STATUS } from '../../constants/statuses';
import { ADMIN_PATHS } from '../../constants/menus';
import { DASHBOARD_RECENT_ROWS } from '../../constants/uiSettings';
import { formatDateTime } from '../../utils/format';
import { findById, getRoleName } from '../../utils/lookups';

function countActive(list) {
  return list.filter((item) => item.status === RECORD_STATUS.ACTIVE).length;
}

/**
 * Admin Dashboard ("/admin/dashboard"), ported from EquipCare_Updated/group-admin/dashboard.*
 * Shows 4 number cards, the hospital list, the first employees, the latest audit events and (Phase 7)
 * the server's scheduled jobs with a "Run now" button.
 */
function AdminDashboardPage() {
  const navigate = useNavigate();

  const [hospitalList, setHospitalList] = useState([]);
  const [roleList, setRoleList] = useState([]);
  const [employeeList, setEmployeeList] = useState([]);
  const [auditLogList, setAuditLogList] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  useEffect(() => {
    loadDashboard();
  }, []);

  async function loadDashboard() {
    try {
      setIsLoading(true);
      setLoadError('');
      const [hospitals, roles, employees, auditLogs] = await Promise.all([
        hospitalService.getHospitals(),
        roleService.getRoles(),
        userService.getUsers(),
        auditService.getAuditLogs(),
      ]);
      setHospitalList(hospitals);
      setRoleList(roles);
      setEmployeeList(employees);
      setAuditLogList(auditLogs);
    } catch (error) {
      setLoadError(error.message);
    } finally {
      setIsLoading(false);
    }
  }

  // Short hospital code for an employee's branch, or "Central".
  function getBranchCode(hospitalId) {
    if (!hospitalId) {
      return 'Central';
    }
    const hospital = findById(hospitalList, 'hospitalId', hospitalId);
    if (hospital) {
      return hospital.hospitalCode;
    }
    return hospitalId;
  }

  const hospitalColumns = [
    { key: 'hospitalCode', label: 'Code', render: (hospital) => <span className="mono">{hospital.hospitalCode}</span> },
    { key: 'hospitalName', label: 'Hospital Name' },
    { key: 'city', label: 'City' },
    { key: 'status', label: 'Status', render: (hospital) => <StatusBadge status={hospital.status} /> },
  ];

  const employeeColumns = [
    { key: 'fullName', label: 'Employee', render: (employee) => <strong>{employee.fullName}</strong> },
    { key: 'roleId', label: 'Role', render: (employee) => getRoleName(roleList, employee.roleId) },
    { key: 'hospitalId', label: 'Branch', render: (employee) => getBranchCode(employee.hospitalId) },
    { key: 'status', label: 'Status', render: (employee) => <StatusBadge status={employee.status} /> },
  ];

  const auditColumns = [
    { key: 'createdAt', label: 'Timestamp', render: (log) => <span className="mono small-text">{formatDateTime(log.createdAt)}</span> },
    { key: 'action', label: 'Action', render: (log) => <span className="pill pill-navy">{log.action}</span> },
    { key: 'summary', label: 'Summary', render: (log) => <span className="small-text">{log.summary}</span> },
  ];

  if (isLoading) {
    return <Loader text="Loading dashboard..." />;
  }

  if (loadError) {
    return <ErrorMessage message={loadError} onRetry={loadDashboard} />;
  }

  return (
    <>
      <div className="callout callout-teal">
        <span>
          <strong>Group Administration &amp; Governance:</strong> Configure hospital branches, system roles, internal employee
          accounts, and platform policies. External rentals operate independently per branch.
        </span>
      </div>

      <div className="kpi-grid">
        <StatCard label="Hospital Branches" value={hospitalList.length} foot={countActive(hospitalList) + ' active →'}
          accent="navy" onClick={() => navigate(ADMIN_PATHS.HOSPITALS)} />
        <StatCard label="Configured Roles" value={roleList.length} foot="RBAC matrix →"
          accent="teal" onClick={() => navigate(ADMIN_PATHS.ROLES)} />
        <StatCard label="Internal Employees" value={employeeList.length} foot={countActive(employeeList) + ' active →'}
          accent="blue" onClick={() => navigate(ADMIN_PATHS.EMPLOYEES)} />
        <StatCard label="Audit Events" value={auditLogList.length} foot="Governance trail →"
          accent="green" onClick={() => navigate(ADMIN_PATHS.AUDIT_LOGS)} />
      </div>

      <div className="grid-2">
        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Hospital Branch Directory</h2>
            <Link className="btn btn-primary btn-xs" to={ADMIN_PATHS.HOSPITALS}>Manage Branches</Link>
          </div>
          <DataTable columns={hospitalColumns} rows={hospitalList} rowKey="hospitalId" pageSize={DASHBOARD_RECENT_ROWS} />
        </div>

        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Employee Role Mapping</h2>
            <Link className="btn btn-primary btn-xs" to={ADMIN_PATHS.EMPLOYEES}>Manage Employees</Link>
          </div>
          <DataTable columns={employeeColumns} rows={employeeList.slice(0, DASHBOARD_RECENT_ROWS)} rowKey="userId" />
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Recent Audit Events</h2>
          <Link className="btn btn-secondary btn-xs" to={ADMIN_PATHS.AUDIT_LOGS}>View Audit Trail</Link>
        </div>
        <DataTable columns={auditColumns} rows={auditLogList.slice(0, DASHBOARD_RECENT_ROWS)} rowKey="auditId"
          emptyText="No audit events recorded yet." />
      </div>

      <ScheduledJobsCard />
    </>
  );
}

export default AdminDashboardPage;
