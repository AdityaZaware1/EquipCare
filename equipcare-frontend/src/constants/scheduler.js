// The services that run background jobs (docs/phase-7-api-contract.md sections 1 and 2).
// serviceKey is the part of the URL after "/api/" (see SCHEDULER_JOBS in apiPaths.js).

export const SCHEDULER_SERVICES = [
  { serviceKey: 'inventory', label: 'Inventory Service' },
  { serviceKey: 'rental', label: 'Rental Service' },
  { serviceKey: 'logistics', label: 'Logistics Service' },
];

// Values of SchedulerRunResponse.status
export const SCHEDULER_RUN_STATUSES = {
  SUCCESS: 'SUCCESS',
  FAILED: 'FAILED',
};

// Display-only states of the "enabled" flag of a job (labels and colours are in statuses.js).
export const JOB_ENABLED_STATES = {
  ENABLED: 'JOB_ENABLED',
  DISABLED: 'JOB_DISABLED',
};
