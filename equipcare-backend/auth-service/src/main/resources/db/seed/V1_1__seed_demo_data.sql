-- =====================================================================
-- auth-service: DEMO DATA for development (copied from EquipCare_Updated/data/employees.json).
--
-- Why the name V1_1? It runs right after V1 (the tables it fills), and a future V2
-- (new tables) still runs after it without any Flyway ordering problem.
--
-- Password for every demo user = the demo passphrase from EquipCare_Updated/CREDENTIALS.txt,
-- stored only as a BCrypt hash. Demo data only, never use it in production.
-- =====================================================================

INSERT INTO app_user (user_id, full_name, email, phone_number, password_hash, role_id, hospital_id, status, created_at, updated_at) VALUES
('EMP-001', 'Dr. Kavita Rao',                    'admin@equipcare.org',          '+91-98480-10001', '$2a$10$i6jtioaFzAXlBhnHydWCLu0yIZAuQFc/R4mmEsX.trc0pOCPtVBzq', 'ROLE-ADMIN',        NULL,       'ACTIVE',   TIMESTAMP '2026-12-08 00:00:00', TIMESTAMP '2026-12-08 00:00:00'),
('EMP-002', 'Arjun Menon',                       'inventory@equipcare.org',      '+91-98480-10002', '$2a$10$i6jtioaFzAXlBhnHydWCLu0yIZAuQFc/R4mmEsX.trc0pOCPtVBzq', 'ROLE-INV-MGR',      NULL,       'ACTIVE',   TIMESTAMP '2026-12-08 00:00:00', TIMESTAMP '2026-12-08 00:00:00'),
('EMP-004', 'Dr. Vikram Sethi',                  'mcgh.manager@equipcare.org',   '+91-98480-10004', '$2a$10$i6jtioaFzAXlBhnHydWCLu0yIZAuQFc/R4mmEsX.trc0pOCPtVBzq', 'ROLE-HOSP-MGR',     'HOSP-001', 'ACTIVE',   TIMESTAMP '2026-12-08 00:00:00', TIMESTAMP '2026-12-08 00:00:00'),
('EMP-005', 'Dr. Ananya Nair',                   'sjstc.manager@equipcare.org',  '+91-98480-10005', '$2a$10$i6jtioaFzAXlBhnHydWCLu0yIZAuQFc/R4mmEsX.trc0pOCPtVBzq', 'ROLE-HOSP-MGR',     'HOSP-002', 'ACTIVE',   TIMESTAMP '2026-12-08 00:00:00', TIMESTAMP '2026-12-08 00:00:00'),
('EMP-006', 'Dr. Rohit Kulkarni',                'lccc.manager@equipcare.org',   '+91-98480-10006', '$2a$10$i6jtioaFzAXlBhnHydWCLu0yIZAuQFc/R4mmEsX.trc0pOCPtVBzq', 'ROLE-HOSP-MGR',     'HOSP-003', 'ACTIVE',   TIMESTAMP '2026-12-08 00:00:00', TIMESTAMP '2026-12-08 00:00:00'),
('EMP-007', 'Suresh Verma',                      'maintenance@equipcare.org',    '+91-98480-10007', '$2a$10$i6jtioaFzAXlBhnHydWCLu0yIZAuQFc/R4mmEsX.trc0pOCPtVBzq', 'ROLE-MAINT',        NULL,       'ACTIVE',   TIMESTAMP '2026-12-08 00:00:00', TIMESTAMP '2026-12-08 00:00:00'),
('EMP-008', 'Priya Nambiar',                     'biomed.sjstc@equipcare.org',   '+91-98480-10008', '$2a$10$i6jtioaFzAXlBhnHydWCLu0yIZAuQFc/R4mmEsX.trc0pOCPtVBzq', 'ROLE-MAINT',        'HOSP-002', 'ACTIVE',   TIMESTAMP '2026-12-08 00:00:00', TIMESTAMP '2026-12-08 00:00:00'),
('EMP-009', 'Karthik Reddy',                     'logistics@equipcare.org',      '+91-98480-10009', '$2a$10$i6jtioaFzAXlBhnHydWCLu0yIZAuQFc/R4mmEsX.trc0pOCPtVBzq', 'ROLE-LOGISTICS',    NULL,       'ACTIVE',   TIMESTAMP '2026-12-08 00:00:00', TIMESTAMP '2026-12-08 00:00:00'),
('EMP-010', 'Imran Siddiqui',                    'dispatch2@equipcare.org',      '+91-98480-10010', '$2a$10$i6jtioaFzAXlBhnHydWCLu0yIZAuQFc/R4mmEsX.trc0pOCPtVBzq', 'ROLE-LOGISTICS',    NULL,       'ACTIVE',   TIMESTAMP '2026-12-08 00:00:00', TIMESTAMP '2026-12-08 00:00:00'),
('EMP-011', 'Rakesh Tiwari (Former)',            'inactive.staff@equipcare.org', '+91-98480-10011', '$2a$10$i6jtioaFzAXlBhnHydWCLu0yIZAuQFc/R4mmEsX.trc0pOCPtVBzq', 'ROLE-HOSP-MGR',     'HOSP-001', 'INACTIVE', TIMESTAMP '2026-12-08 00:00:00', TIMESTAMP '2026-12-08 00:00:00'),
('EMP-013', 'Meenakshi Joshi',                   'sanitization@equipcare.org',   '+91-98480-10013', '$2a$10$i6jtioaFzAXlBhnHydWCLu0yIZAuQFc/R4mmEsX.trc0pOCPtVBzq', 'ROLE-SANITIZATION', NULL,       'ACTIVE',   TIMESTAMP '2026-12-08 00:00:00', TIMESTAMP '2026-12-08 00:00:00'),
('EXT-DEMO-01', 'Horizon Partner Clinic (Preview)', 'partner@external-demo.org', '+91-98480-20001', '$2a$10$i6jtioaFzAXlBhnHydWCLu0yIZAuQFc/R4mmEsX.trc0pOCPtVBzq', 'ROLE-EXTERNAL',     NULL,       'ACTIVE',   TIMESTAMP '2026-12-08 00:00:00', TIMESTAMP '2026-12-08 00:00:00'),
('EXT-DEMO-02', 'Dr. Neha Kulkarni',             'renter2@lifecare.in',          '+91-98220-20002', '$2a$10$i6jtioaFzAXlBhnHydWCLu0yIZAuQFc/R4mmEsX.trc0pOCPtVBzq', 'ROLE-EXTERNAL',     NULL,       'ACTIVE',   TIMESTAMP '2026-12-08 00:00:00', TIMESTAMP '2026-12-08 00:00:00'),
('EXT-DEMO-03', 'Rohan Deshpande',               'renter3@apollohome.in',        '+91-98450-30003', '$2a$10$i6jtioaFzAXlBhnHydWCLu0yIZAuQFc/R4mmEsX.trc0pOCPtVBzq', 'ROLE-EXTERNAL',     NULL,       'ACTIVE',   TIMESTAMP '2026-12-08 00:00:00', TIMESTAMP '2026-12-08 00:00:00');

-- Renter profiles for the 3 demo renters.
-- EXT-DEMO-01 has no organization/address in the prototype JSON, so we use its display name
-- and the address from the prototype's renter-profile.json.
INSERT INTO renter_profile (user_id, organization_name, address, alternate_phone, kyc_status, created_at) VALUES
('EXT-DEMO-01', 'Horizon Partner Clinic',    'Flat 301, Green Heights, Pune, Maharashtra - 411014', '+91 9876543211', 'VERIFIED', TIMESTAMP '2026-12-08 00:00:00'),
('EXT-DEMO-02', 'LifeCare Nursing Home',     'Plot 14, Baner Road, Pune - 411045',                  NULL,             'VERIFIED', TIMESTAMP '2026-12-08 00:00:00'),
('EXT-DEMO-03', 'Apollo Home Care Services', '22 Indiranagar 2nd Stage, Bengaluru - 560038',        NULL,             'VERIFIED', TIMESTAMP '2026-12-08 00:00:00');

-- The highest demo employee number is 13 (EMP-013), so the next new employee gets EMP-014.
-- Demo renters use the special ids EXT-DEMO-xx, so new renters simply start at EXT-001.
SELECT setval('employee_id_seq', 13);
