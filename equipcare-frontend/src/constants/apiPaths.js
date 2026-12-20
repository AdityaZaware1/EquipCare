// Every backend URL used by the React app (see docs/phase-1-api-contract.md).
// The base address (http://localhost:8080) comes from .env (VITE_API_BASE_URL),
// so here we only write the part after it.
//
// Paths that need an id are small functions, for example HOSPITAL_BY_ID('HOSP-001').

export const API_PATHS = {
  // auth-service
  LOGIN: '/api/auth/login',
  REGISTER: '/api/auth/register',
  ME: '/api/auth/me',
  USERS: '/api/auth/users',
  USER_BY_ID: (userId) => '/api/auth/users/' + userId,
  USER_STATUS: (userId) => '/api/auth/users/' + userId + '/status',

  // org-service: hospitals
  HOSPITALS: '/api/org/hospitals',
  HOSPITAL_BY_ID: (hospitalId) => '/api/org/hospitals/' + hospitalId,
  HOSPITAL_STATUS: (hospitalId) => '/api/org/hospitals/' + hospitalId + '/status',

  // org-service: roles
  ROLES: '/api/org/roles',
  ROLE_BY_ID: (roleId) => '/api/org/roles/' + roleId,

  // org-service: settings, audit logs, notifications
  SETTINGS: '/api/org/settings',
  AUDIT_LOGS: '/api/org/audit-logs',
  MY_NOTIFICATIONS: '/api/org/notifications/me',
  NOTIFICATION_READ: (notificationId) => '/api/org/notifications/' + notificationId + '/read',
  NOTIFICATIONS_READ_ALL: '/api/org/notifications/read-all',

  // inventory-service (see docs/phase-2-api-contract.md)
  CATEGORIES: '/api/inventory/categories',
  CATEGORY_BY_ID: (categoryId) => '/api/inventory/categories/' + categoryId,
  MODELS: '/api/inventory/models',
  MODEL_BY_ID: (modelId) => '/api/inventory/models/' + modelId,
  ASSETS: '/api/inventory/assets',
  ASSETS_BATCH: '/api/inventory/assets/batch',
  ASSET_BY_ID: (assetId) => '/api/inventory/assets/' + assetId,
  ASSET_HISTORY: (assetId) => '/api/inventory/assets/' + assetId + '/history',
  ASSET_RECLASSIFY: (assetId) => '/api/inventory/assets/' + assetId + '/reclassify',
  ASSET_RETIRE: (assetId) => '/api/inventory/assets/' + assetId + '/retire',
  ASSET_USAGE: (assetId) => '/api/inventory/assets/' + assetId + '/usage',
  RESERVES: '/api/inventory/reserves',
  RESERVE_BY_ID: (reserveId) => '/api/inventory/reserves/' + reserveId,
  INVENTORY_DASHBOARD_SUMMARY: '/api/inventory/dashboard/summary',

  // inventory-service: internal sharing workflow (see docs/phase-3-api-contract.md)
  REQUESTS: '/api/inventory/requests',
  REQUEST_BY_ID: (requestId) => '/api/inventory/requests/' + requestId,
  REQUEST_CANCEL: (requestId) => '/api/inventory/requests/' + requestId + '/cancel',
  REQUEST_ELIGIBLE_STOCK: (requestId) => '/api/inventory/requests/' + requestId + '/eligible-stock',
  REQUEST_DECISION: (requestId) => '/api/inventory/requests/' + requestId + '/decision',
  ALLOCATIONS: '/api/inventory/allocations',
  ALLOCATION_CANCEL: (allocationId) => '/api/inventory/allocations/' + allocationId + '/cancel',
  TRANSFERS: '/api/inventory/transfers',
  TRANSFER_BY_ID: (transferId) => '/api/inventory/transfers/' + transferId,
  TRANSFER_SCHEDULE_PICKUP: (transferId) => '/api/inventory/transfers/' + transferId + '/schedule-pickup',
  TRANSFER_DISPATCH: (transferId) => '/api/inventory/transfers/' + transferId + '/dispatch',
  TRANSFER_DELIVER: (transferId) => '/api/inventory/transfers/' + transferId + '/deliver',
  TRANSFER_EXCEPTION: (transferId) => '/api/inventory/transfers/' + transferId + '/exception',
  TRANSFER_RECEIPT: (transferId) => '/api/inventory/transfers/' + transferId + '/receipt',
  LOGISTICS_DASHBOARD_SUMMARY: '/api/inventory/dashboard/logistics-summary',

  // inventory-service: equipment readiness (see docs/phase-4-api-contract.md section 1)
  READINESS: '/api/inventory/readiness',
  READINESS_SUMMARY: '/api/inventory/readiness/summary',

  // maintenance-service: recording outcomes, records, tickets, dashboards (docs/phase-4-api-contract.md section 3)
  ASSET_MAINTENANCE: (assetId) => '/api/maintenance/assets/' + assetId + '/maintenance',
  ASSET_CALIBRATION: (assetId) => '/api/maintenance/assets/' + assetId + '/calibration',
  ASSET_INSPECTION: (assetId) => '/api/maintenance/assets/' + assetId + '/inspection',
  MAINTENANCE_RECORDS: '/api/maintenance/records/maintenance',
  CALIBRATION_RECORDS: '/api/maintenance/records/calibration',
  INSPECTION_RECORDS: '/api/maintenance/records/inspection',
  TICKETS: '/api/maintenance/tickets',
  TICKET_ASSIGN: (ticketId) => '/api/maintenance/tickets/' + ticketId + '/assign',
  TICKET_CERTIFY: (ticketId) => '/api/maintenance/tickets/' + ticketId + '/certify',
  TICKET_FEEDBACK: (ticketId) => '/api/maintenance/tickets/' + ticketId + '/feedback',
  MAINTENANCE_DASHBOARD_SUMMARY: '/api/maintenance/dashboard/maintenance-summary',

  // maintenance-service: sanitization
  SANITIZATION_REQUESTS: '/api/maintenance/sanitization/requests',
  SANITIZE_ASSET: (assetId) => '/api/maintenance/sanitization/assets/' + assetId,
  SANITIZATION_CERTIFICATES: '/api/maintenance/sanitization/certificates',
  SANITIZATION_QUEUE: '/api/maintenance/sanitization/queue',
  SANITIZATION_DASHBOARD_SUMMARY: '/api/maintenance/dashboard/sanitization-summary',

  // auth-service: the external renter's own profile (docs/phase-5-api-contract.md section 4)
  RENTER_PROFILE: '/api/auth/me/profile',

  // rental-service: catalog, cart, requests, rentals, dashboards (docs/phase-5-api-contract.md section 5)
  CATALOG: '/api/rental/catalog',
  CATALOG_ITEM_BY_ID: (catalogItemId) => '/api/rental/catalog/' + catalogItemId,
  CATALOG_PUBLISHABLE_ASSETS: '/api/rental/catalog/publishable-assets',
  CATALOG_PUBLISH: (catalogItemId) => '/api/rental/catalog/' + catalogItemId + '/publish',
  CATALOG_UNPUBLISH: (catalogItemId) => '/api/rental/catalog/' + catalogItemId + '/unpublish',
  CART: '/api/rental/cart',
  CART_ITEM: (catalogItemId) => '/api/rental/cart/' + catalogItemId,
  RENTAL_REQUESTS: '/api/rental/requests',
  RENTAL_REQUEST_BY_ID: (requestId) => '/api/rental/requests/' + requestId,
  RENTAL_REQUEST_CANCEL: (requestId) => '/api/rental/requests/' + requestId + '/cancel',
  RENTAL_REQUEST_DECISION: (requestId) => '/api/rental/requests/' + requestId + '/decision',
  RENTALS: '/api/rental/rentals',
  RENTAL_BY_ID: (rentalId) => '/api/rental/rentals/' + rentalId,
  RENTER_DASHBOARD_SUMMARY: '/api/rental/dashboard/renter-summary',
  HOSPITAL_RENTAL_SUMMARY: '/api/rental/dashboard/hospital-summary',

  // rental-service: extensions, returns and recalls (docs/phase-6-api-contract.md section 4)
  RENTAL_EXTENSIONS: (rentalId) => '/api/rental/rentals/' + rentalId + '/extensions',
  EXTENSION_DECISION: (extensionId) => '/api/rental/extensions/' + extensionId + '/decision',
  EXTENSION_CANCEL: (extensionId) => '/api/rental/extensions/' + extensionId + '/cancel',
  RENTAL_RETURN: (rentalId) => '/api/rental/rentals/' + rentalId + '/return',
  RENTAL_RECALL: (rentalId) => '/api/rental/rentals/' + rentalId + '/recall',
  RETURNS: '/api/rental/returns',
  RETURN_CONFIRM_RECEIPT: (returnId) => '/api/rental/returns/' + returnId + '/confirm-receipt',
  RETURN_COMPLETE: (returnId) => '/api/rental/returns/' + returnId + '/complete',
  RECALLS: '/api/rental/recalls',

  // logistics-service: rental delivery jobs, deliveries with OTP, drivers (docs/phase-6-api-contract.md section 3)
  LOGISTICS_JOBS: '/api/logistics/jobs',
  LOGISTICS_JOB_BY_ID: (jobId) => '/api/logistics/jobs/' + jobId,
  LOGISTICS_JOB_ASSIGN: (jobId) => '/api/logistics/jobs/' + jobId + '/assign',
  DELIVERIES: '/api/logistics/deliveries',
  DELIVERY_BY_ID: (deliveryId) => '/api/logistics/deliveries/' + deliveryId,
  DELIVERIES_BY_RENTAL: (rentalId) => '/api/logistics/deliveries/by-rental/' + rentalId,
  DELIVERY_STAGE: (deliveryId) => '/api/logistics/deliveries/' + deliveryId + '/stage',
  DELIVERY_NOTES: (deliveryId) => '/api/logistics/deliveries/' + deliveryId + '/notes',
  DELIVERY_VERIFY_OTP: (deliveryId) => '/api/logistics/deliveries/' + deliveryId + '/verify-otp',
  DELIVERY_RESEND_OTP: (deliveryId) => '/api/logistics/deliveries/' + deliveryId + '/resend-otp',
  PERSONNEL: '/api/logistics/personnel',
  PERSONNEL_BY_ID: (personnelId) => '/api/logistics/personnel/' + personnelId,
  LOGISTICS_RENTAL_SUMMARY: '/api/logistics/dashboard/rental-summary',

  // logistics-service: support tickets (docs/phase-7-api-contract.md section 4)
  SUPPORT_TICKETS: '/api/logistics/support-tickets',
  SUPPORT_TICKET_BY_ID: (ticketId) => '/api/logistics/support-tickets/' + ticketId,
  SUPPORT_TICKETS_SUMMARY: '/api/logistics/support-tickets/summary',
  SUPPORT_TICKET_START: (ticketId) => '/api/logistics/support-tickets/' + ticketId + '/start',
  SUPPORT_TICKET_RESOLVE: (ticketId) => '/api/logistics/support-tickets/' + ticketId + '/resolve',

  // Reports (docs/phase-7-api-contract.md section 5)
  LOGISTICS_REPORT_SUMMARY: '/api/logistics/reports/summary',
  LOGISTICS_REPORT_DELIVERIES: '/api/logistics/reports/deliveries',
  HOSPITAL_REPORT: '/api/rental/reports/hospital',
  HOSPITAL_REPORT_CATALOG_ROWS: '/api/rental/reports/hospital/catalog-rows',

  // Scheduled jobs: the same three endpoints in inventory, rental and logistics (docs/phase-7-api-contract.md section 1).
  // serviceKey is one of SCHEDULER_SERVICES[].serviceKey in constants/scheduler.js ('inventory', 'rental', 'logistics').
  SCHEDULER_JOBS: (serviceKey) => '/api/' + serviceKey + '/scheduler/jobs',
  SCHEDULER_RUNS: (serviceKey) => '/api/' + serviceKey + '/scheduler/runs',
  SCHEDULER_RUN: (serviceKey) => '/api/' + serviceKey + '/scheduler/run',
};

// HTTP status codes we react to in the code.
export const HTTP_STATUS = {
  UNAUTHORIZED: 401,
  FORBIDDEN: 403,
};
