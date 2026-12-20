-- =====================================================================
-- rental-service: DEMO DATA for development.
-- Ported from EquipCare_Updated/data/rental-catalog.json (rates, deposits, minimum days, tags, descriptions).
-- Each catalog item points to the matching RENTAL_POOL asset of inventory-service's V4_1 seed.
--
-- Demo story:
--   * RC-000003 (ECG Machine, MCGH) is RESERVED by a PENDING request RR-000001 of EXT-DEMO-01
--     (inventory's seed has the asset EQ-DGN-000103 RESERVED too).
--   * RR-000002 (Ventilator, SJSTC) was REJECTED, so RC-000002 is AVAILABLE again.
--   * EXT-DEMO-01 has 1 item in the cart (RC-000006, Infusion Pump).
--   * Nothing is APPROVED yet (Phase 6 data comes later).
-- =====================================================================

INSERT INTO catalog_item (catalog_item_id, asset_id, hospital_id, rental_category, display_name, daily_rate, security_deposit, min_rental_days, delivery_available, tag, description, catalog_status, published, version, created_by, created_at, updated_at) VALUES
('RC-000001', 'EQ-DGN-000101', 'HOSP-001', 'IMAGING',      'MRI Scanner',         5000, 25000, 3, TRUE, 'Hospital Grade Equipment', 'Advanced diagnostic MRI scanner designed for high-resolution imaging. Ideal for hospitals, diagnostic centers and specialized healthcare facilities. Includes compliance certification and maintenance support.', 'AVAILABLE', TRUE, 0, 'EMP-004', TIMESTAMP '2026-12-10 10:00:00', TIMESTAMP '2026-12-10 10:00:00'),
('RC-000002', 'EQ-RSP-000102', 'HOSP-002', 'RESPIRATORY',  'Ventilator',          3500, 15000, 2, TRUE, 'ICU Compatible',           'ICU-grade invasive and non-invasive mechanical ventilator with adaptive pressure support, real-time waveform monitoring, and internal battery backup.', 'AVAILABLE', TRUE, 0, 'EMP-005', TIMESTAMP '2026-12-10 10:00:00', TIMESTAMP '2026-12-16 15:00:00'),
('RC-000003', 'EQ-DGN-000103', 'HOSP-001', 'DIAGNOSTIC',   'ECG Machine',         1200, 6000,  1, TRUE, 'Portable Unit',            '12-lead resting ECG machine with automated Marquette interpretation, high-contrast color display, and thermal printer for rapid cardiac diagnostics.', 'RESERVED',  TRUE, 0, 'EMP-004', TIMESTAMP '2026-12-10 10:00:00', TIMESTAMP '2026-12-17 11:00:00'),
('RC-000004', 'EQ-MOB-000104', 'HOSP-002', 'MOBILITY',     'Wheelchair',          300,  1500,  1, TRUE, 'Patient Transport',        'Lightweight foldable aluminum patient transport wheelchair with ergonomic armrests, detachable footrests, and dual attendant hand brakes.', 'AVAILABLE', TRUE, 0, 'EMP-005', TIMESTAMP '2026-12-10 10:00:00', TIMESTAMP '2026-12-10 10:00:00'),
('RC-000005', 'EQ-PCR-000105', 'HOSP-003', 'PATIENT_CARE', 'Hospital Bed',        1500, 8000,  3, TRUE, 'Electric Bed',             '5-function motorized ICU/ward hospital bed with collapsible side rails, nurse control panel, IV pole mounts, and pressure-relief mattress.', 'AVAILABLE', TRUE, 0, 'EMP-006', TIMESTAMP '2026-12-10 10:00:00', TIMESTAMP '2026-12-10 10:00:00'),
('RC-000006', 'EQ-INF-000106', 'HOSP-001', 'THERAPY',      'Infusion Pump',       850,  4000,  2, TRUE, 'Precision Device',         'Volumetric smart infusion pump engineered for high-precision IV fluid and medication delivery with built-in drug library and occlusion alarms.', 'AVAILABLE', TRUE, 0, 'EMP-004', TIMESTAMP '2026-12-10 10:00:00', TIMESTAMP '2026-12-10 10:00:00'),
('RC-000007', 'EQ-MON-000107', 'HOSP-002', 'MONITORING',   'Patient Monitor',     1800, 9000,  2, TRUE, 'Multi Parameter Device',   'Multi-parameter bedside patient monitor tracking ECG, SpO2, NIBP, respiration, and dual-channel temperature with touchscreen interface.', 'AVAILABLE', TRUE, 0, 'EMP-005', TIMESTAMP '2026-12-10 10:00:00', TIMESTAMP '2026-12-10 10:00:00'),
('RC-000008', 'EQ-RSP-000108', 'HOSP-003', 'RESPIRATORY',  'Oxygen Concentrator', 600,  3000,  1, TRUE, 'Home Care Ready',          'Continuous 5 LPM medical oxygen concentrator delivering 93% ± 3% purity with whisper-quiet operation, nebulizer port, and purity sensor.', 'AVAILABLE', TRUE, 0, 'EMP-006', TIMESTAMP '2026-12-10 10:00:00', TIMESTAMP '2026-12-10 10:00:00');

-- The demo renter's cart.
INSERT INTO cart_item (user_id, catalog_item_id, added_at) VALUES
('EXT-DEMO-01', 'RC-000006', TIMESTAMP '2026-12-15 09:00:00');

-- Two requests of the demo renter. Cost = days x daily rate (start and end day included).
INSERT INTO rental_request (request_id, contract_no, renter_id, renter_name, catalog_item_id, asset_id, hospital_id, facility_name, delivery_address, start_date, end_date, duration_days, daily_rate, rental_cost, security_deposit, status, notes, decision_notes, decided_by, decided_at, created_at, updated_at) VALUES
('RR-000001', 'CNT-000001', 'EXT-DEMO-01', 'Horizon Partner Clinic (Preview)', 'RC-000003', 'EQ-DGN-000103', 'HOSP-001', 'Horizon Partner Clinic', 'Flat 301, Green Heights, Pune, Maharashtra - 411014', DATE '2026-12-22', DATE '2026-12-26', 5, 1200, 6000, 6000, 'PENDING', 'Needed for a weekend cardiac screening camp.', NULL, NULL, NULL, TIMESTAMP '2026-12-17 11:00:00', TIMESTAMP '2026-12-17 11:00:00'),
('RR-000002', 'CNT-000002', 'EXT-DEMO-01', 'Horizon Partner Clinic (Preview)', 'RC-000002', 'EQ-RSP-000102', 'HOSP-002', 'Horizon Partner Clinic', 'Flat 301, Green Heights, Pune, Maharashtra - 411014', DATE '2026-12-18', DATE '2026-12-20', 3, 3500, 10500, 15000, 'REJECTED', 'Home ventilation support for a post-operative patient.', 'Unit is booked for an internal ICU surge this week.', 'EMP-005', TIMESTAMP '2026-12-16 15:00:00', TIMESTAMP '2026-12-15 10:30:00', TIMESTAMP '2026-12-16 15:00:00');

-- Move the number generators past the demo data: next RC-000009, RR-000003, CNT-000003, RNT-000001.
SELECT setval('catalog_item_id_seq', 8);
SELECT setval('rental_request_id_seq', 2);
SELECT setval('contract_no_seq', 2);
