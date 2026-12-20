-- =====================================================================
-- org-service: DEMO DATA for development
-- (copied from EquipCare_Updated/data/hospitals.json, roles.json and settings.json).
--
-- Why the name V1_1? It runs right after V1 (the tables it fills), and a future V2
-- (new tables) still runs after it without any Flyway ordering problem.
-- =====================================================================

INSERT INTO hospital (hospital_id, hospital_name, hospital_code, address, city, state, contact_phone, email, distance_from_central_km, status, created_at, updated_at) VALUES
('HOSP-001', 'Metro Care General Hospital',       'MCGH',  '420 Meridian Health Blvd',  'Hyderabad',    'Telangana', '+91-40-5550-0101', 'ops.mcgh@equipcare.org',  12, 'ACTIVE',   TIMESTAMP '2026-12-08 00:00:00', TIMESTAMP '2026-12-08 00:00:00'),
('HOSP-002', 'St. Jude Surgical & Trauma Center', 'SJSTC', '88 Jubilee Medical Avenue', 'Hyderabad',    'Telangana', '+91-40-5550-0202', 'ops.sjstc@equipcare.org', 24, 'ACTIVE',   TIMESTAMP '2026-12-08 00:00:00', TIMESTAMP '2026-12-08 00:00:00'),
('HOSP-003', 'Lifeline Cardiac & Critical Care',  'LCCC',  '15 Harbour View Road',      'Secunderabad', 'Telangana', '+91-40-5550-0303', 'ops.lccc@equipcare.org',  18, 'ACTIVE',   TIMESTAMP '2026-12-08 00:00:00', TIMESTAMP '2026-12-08 00:00:00'),
('HOSP-004', 'CarePlus North Wing (Standby)',     'CPNW',  '910 Outer Ring Parkway',    'Medchal',      'Telangana', '+91-40-5550-0404', 'ops.cpnw@equipcare.org',  36, 'INACTIVE', TIMESTAMP '2026-12-08 00:00:00', TIMESTAMP '2026-12-08 00:00:00');

-- created_at goes up by one second per role, so the list keeps the prototype's order.
INSERT INTO role (role_id, role_name, description, status, created_at, updated_at) VALUES
('ROLE-ADMIN',        'Group Admin',                   'Centralized organization governance, branch creation, role configuration, and employee access management.',                                   'ACTIVE', TIMESTAMP '2026-12-08 00:00:01', TIMESTAMP '2026-12-08 00:00:01'),
('ROLE-INV-MGR',      'Centralized Inventory Manager', 'Controls organization-wide equipment registry, pools, reserves, request fulfillment, allocations, and readiness monitoring.',                'ACTIVE', TIMESTAMP '2026-12-08 00:00:02', TIMESTAMP '2026-12-08 00:00:02'),
('ROLE-HOSP-MGR',     'Hospital Manager',              'Branch-level operational manager. Views assigned hospital equipment, submits requests, and confirms incoming deliveries.',                    'ACTIVE', TIMESTAMP '2026-12-08 00:00:03', TIMESTAMP '2026-12-08 00:00:03'),
('ROLE-MAINT',        'Maintenance Team',              'Biomedical engineering team performing preventive/corrective maintenance, calibration, safety inspections, and clearances.',                'ACTIVE', TIMESTAMP '2026-12-08 00:00:04', TIMESTAMP '2026-12-08 00:00:04'),
('ROLE-LOGISTICS',    'Logistics Team',                'Coordinates physical pickup, dispatch, shipment tracking, delivery confirmation, and transport exceptions.',                                 'ACTIVE', TIMESTAMP '2026-12-08 00:00:05', TIMESTAMP '2026-12-08 00:00:05'),
('ROLE-EXTERNAL',     'External Users / Renters',      'External healthcare partners authorized to browse, reserve, extend, and return hospital rental equipment.',                                  'ACTIVE', TIMESTAMP '2026-12-08 00:00:06', TIMESTAMP '2026-12-08 00:00:06'),
('ROLE-SANITIZATION', 'Cleaning & Sanitization Team',  'Biomedical sanitization specialists responsible for equipment disinfection, condition verification, and issuing sanitization certificates.', 'ACTIVE', TIMESTAMP '2026-12-08 00:00:07', TIMESTAMP '2026-12-08 00:00:07');

INSERT INTO role_permission (role_id, permission) VALUES
('ROLE-ADMIN', 'MANAGE_HOSPITALS'),
('ROLE-ADMIN', 'MANAGE_ROLES'),
('ROLE-ADMIN', 'MANAGE_EMPLOYEES'),
('ROLE-ADMIN', 'MANAGE_SETTINGS'),
('ROLE-ADMIN', 'VIEW_AUDIT_LOGS'),
('ROLE-INV-MGR', 'REGISTER_EQUIPMENT'),
('ROLE-INV-MGR', 'EDIT_EQUIPMENT'),
('ROLE-INV-MGR', 'RECLASSIFY_POOL'),
('ROLE-INV-MGR', 'RETIRE_EQUIPMENT'),
('ROLE-INV-MGR', 'MANAGE_CATEGORIES_MODELS'),
('ROLE-INV-MGR', 'MANAGE_RESERVES'),
('ROLE-INV-MGR', 'REVIEW_REQUESTS'),
('ROLE-INV-MGR', 'APPROVE_ALLOCATION'),
('ROLE-INV-MGR', 'MONITOR_TRANSFERS'),
('ROLE-INV-MGR', 'MONITOR_READINESS'),
('ROLE-HOSP-MGR', 'VIEW_BRANCH_INVENTORY'),
('ROLE-HOSP-MGR', 'SUBMIT_REQUEST'),
('ROLE-HOSP-MGR', 'CONFIRM_RECEIPT'),
('ROLE-HOSP-MGR', 'REPORT_FAULT'),
('ROLE-HOSP-MGR', 'VIEW_BRANCH_RESERVES'),
('ROLE-MAINT', 'VIEW_MAINTENANCE_QUEUE'),
('ROLE-MAINT', 'RECORD_MAINTENANCE'),
('ROLE-MAINT', 'RECORD_CALIBRATION'),
('ROLE-MAINT', 'RECORD_INSPECTION'),
('ROLE-MAINT', 'ISSUE_CLEARANCE'),
('ROLE-LOGISTICS', 'VIEW_TRANSFERS'),
('ROLE-LOGISTICS', 'ACCEPT_TRANSFER'),
('ROLE-LOGISTICS', 'DISPATCH_TRANSFER'),
('ROLE-LOGISTICS', 'DELIVER_TRANSFER'),
('ROLE-LOGISTICS', 'RECORD_TRANSPORT_EXCEPTION'),
('ROLE-EXTERNAL', 'VIEW_RENTAL_PREVIEW'),
('ROLE-SANITIZATION', 'VIEW_SANITIZATION_QUEUE'),
('ROLE-SANITIZATION', 'PERFORM_SANITIZATION'),
('ROLE-SANITIZATION', 'ISSUE_SANITIZATION_CERT'),
('ROLE-SANITIZATION', 'VIEW_SANITIZATION_CERTS');

-- The single settings row (the prototype's "demoPassphraseHint" is intentionally NOT copied).
INSERT INTO system_setting (setting_id, organization_name, ownership_model, external_rental_enabled, auto_return_on_transfer,
                            calibration_warning_days, pool_ratio_fixed_reserve, pool_ratio_internal_sharing, pool_ratio_rental,
                            cost_allocation_policy, central_storage_name, updated_at, updated_by) VALUES
(1, 'EquipCare Health Network', 'CENTRALIZED_ORGANIZATION', TRUE, FALSE,
 14, 50, 40, 10,
 'TRANSPORT_ONLY_SHARED', 'Central Equipment Hub (Warehouse A)', TIMESTAMP '2026-12-08 00:00:00', NULL);

-- A few welcome notifications.
INSERT INTO notification (notification_id, target_roles, target_hospital_id, target_user_id, severity, title, message, link_path, reference_id, created_at) VALUES
('NOTIF-000001', NULL,           NULL, NULL, 'INFO', 'Welcome to EquipCare',     'EquipCare is now running on the new platform. Your data is saved securely on the server.', NULL,                  NULL, TIMESTAMP '2026-12-08 09:00:00'),
('NOTIF-000002', 'ROLE-ADMIN',   NULL, NULL, 'INFO', 'Review platform policies', 'Please review the pool ratios and rental settings in Platform Policies.',                  '/admin/policies',     NULL, TIMESTAMP '2026-12-08 09:05:00'),
('NOTIF-000003', 'ROLE-ADMIN',   NULL, NULL, 'WARNING', 'Inactive branch',       'CarePlus North Wing (CPNW) is inactive. Activate it before assigning equipment.',        '/admin/hospitals',    'HOSP-004', TIMESTAMP '2026-12-08 09:10:00');

-- Next new ids: HOSP-005, ROLE-008, AUD-000001, NOTIF-000004.
-- (setval(x, n) means "the last number used was n", so the next one is n + 1.)
SELECT setval('hospital_id_seq', 4);
SELECT setval('role_id_seq', 7);
SELECT setval('notification_id_seq', 3);
