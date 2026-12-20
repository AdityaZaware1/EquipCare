// All permission codes known in the system (copied from EquipCare_Updated/data/roles.json).
// The Roles page shows them as checkboxes, grouped by area.

export const PERMISSION_GROUPS = [
  {
    title: 'Group Admin',
    permissions: ['MANAGE_HOSPITALS', 'MANAGE_ROLES', 'MANAGE_EMPLOYEES', 'MANAGE_SETTINGS', 'VIEW_AUDIT_LOGS'],
  },
  {
    title: 'Central Inventory',
    permissions: [
      'REGISTER_EQUIPMENT',
      'EDIT_EQUIPMENT',
      'RECLASSIFY_POOL',
      'RETIRE_EQUIPMENT',
      'MANAGE_CATEGORIES_MODELS',
      'MANAGE_RESERVES',
      'REVIEW_REQUESTS',
      'APPROVE_ALLOCATION',
      'MONITOR_TRANSFERS',
      'MONITOR_READINESS',
    ],
  },
  {
    title: 'Hospital Branch',
    permissions: ['VIEW_BRANCH_INVENTORY', 'SUBMIT_REQUEST', 'CONFIRM_RECEIPT', 'REPORT_FAULT', 'VIEW_BRANCH_RESERVES'],
  },
  {
    title: 'Maintenance',
    permissions: ['VIEW_MAINTENANCE_QUEUE', 'RECORD_MAINTENANCE', 'RECORD_CALIBRATION', 'RECORD_INSPECTION', 'ISSUE_CLEARANCE'],
  },
  {
    title: 'Sanitization',
    permissions: ['VIEW_SANITIZATION_QUEUE', 'PERFORM_SANITIZATION', 'ISSUE_SANITIZATION_CERT', 'VIEW_SANITIZATION_CERTS'],
  },
  {
    title: 'Logistics',
    permissions: ['VIEW_TRANSFERS', 'ACCEPT_TRANSFER', 'DISPATCH_TRANSFER', 'DELIVER_TRANSFER', 'RECORD_TRANSPORT_EXCEPTION'],
  },
  {
    title: 'External Renter',
    permissions: ['VIEW_RENTAL_PREVIEW'],
  },
];
