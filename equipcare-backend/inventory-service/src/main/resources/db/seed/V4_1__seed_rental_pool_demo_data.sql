-- =====================================================================
-- inventory-service: V4_1 - Phase 5 demo data (development only).
--
-- The 8 rental catalog units of the prototype (EquipCare_Updated/data/rental-catalog.json) become real
-- RENTAL_POOL assets, owned by the same hospitals, with the same names, manufacturers, models and serials.
-- rental-service's own seed (RC-000001 ... RC-000008) links its catalog items to these asset ids.
--
-- Ids: the numbers 101-108 are a reserved "rental demo" block. Why not 13-20? Developer databases already
-- hold assets registered while testing (EQ-MON-000013 ...), so low numbers could clash. The sequences are
-- moved past the block afterwards, so new registrations never collide with these ids.
--
-- Changes from the prototype data:
--   * condition "Fair" does not exist in our enum: every unit is GOOD (all units are ready to rent).
--   * "Imaging" / "Diagnostic" units go to the existing Diagnostic category, "Therapy" (infusion pump)
--     to Infusion, "Patient Care" (hospital bed) to a NEW category CAT-PCARE (code PCR).
--   * EQ-DGN-000103 (ECG Machine, MCGH) is RESERVED, because rental-service's seed has a PENDING
--     request RR-000001 for it (one device = one booking at a time).
--   * Central EQ-VNT-000012 stays as it is: a rental unit no hospital has published yet.
-- =====================================================================

-- New category for beds and other patient-care furniture (no calibration).
INSERT INTO equipment_category (category_id, category_name, category_code, description, calibration_applicable, maintenance_applicable, default_maintenance_interval_days, default_calibration_interval_days, pool_split_fixed_pct, pool_split_sharing_pct, pool_split_rental_pct, status, created_at, updated_at) VALUES
('CAT-PCARE', 'Patient Care Equipment', 'PCR', 'Motorized hospital beds, patient lifts and ward care furniture.', FALSE, TRUE, 120, 0, 20, 40, 40, 'ACTIVE', TIMESTAMP '2026-12-19 00:00:00', TIMESTAMP '2026-12-19 00:00:00');

-- 8 models (one per prototype rental unit).
INSERT INTO equipment_model (model_id, category_id, equipment_name, manufacturer, model_number, description, specifications, default_lifespan_years, default_maintenance_interval_days, default_calibration_interval_days, status, created_at, updated_at) VALUES
('MOD-101', 'CAT-DIAG',  'MRI Scanner',         'Siemens',       'MRI-X200',        'Advanced diagnostic MRI scanner for high-resolution imaging.',              NULL, 10, 90,  180, 'ACTIVE', TIMESTAMP '2026-12-19 00:00:00', TIMESTAMP '2026-12-19 00:00:00'),
('MOD-102', 'CAT-RESP',  'Ventilator',          'Philips',       'Trilogy-EVO',     'ICU-grade invasive and non-invasive mechanical ventilator.',               NULL, 10, 60,  180, 'ACTIVE', TIMESTAMP '2026-12-19 00:00:00', TIMESTAMP '2026-12-19 00:00:00'),
('MOD-103', 'CAT-DIAG',  'ECG Machine',         'GE Healthcare', 'MAC-2000',        '12-lead resting ECG machine with automated interpretation.',               NULL, 8,  90,  180, 'ACTIVE', TIMESTAMP '2026-12-19 00:00:00', TIMESTAMP '2026-12-19 00:00:00'),
('MOD-104', 'CAT-MOB',   'Wheelchair',          'Karma Medical', 'KM-8520',         'Lightweight foldable aluminum patient transport wheelchair.',              NULL, 6,  180, 0,   'ACTIVE', TIMESTAMP '2026-12-19 00:00:00', TIMESTAMP '2026-12-19 00:00:00'),
('MOD-105', 'CAT-PCARE', 'Hospital Bed',        'Stryker',       'SV2-Electric',    '5-function motorized ICU/ward hospital bed.',                              NULL, 10, 120, 0,   'ACTIVE', TIMESTAMP '2026-12-19 00:00:00', TIMESTAMP '2026-12-19 00:00:00'),
('MOD-106', 'CAT-INF',   'Infusion Pump',       'B. Braun',      'Infusomat-Space', 'Volumetric smart infusion pump with built-in drug library.',               NULL, 7,  90,  180, 'ACTIVE', TIMESTAMP '2026-12-19 00:00:00', TIMESTAMP '2026-12-19 00:00:00'),
('MOD-107', 'CAT-MON',   'Patient Monitor',     'Mindray',       'BeneVision-N12',  'Multi-parameter bedside patient monitor.',                                 NULL, 8,  90,  180, 'ACTIVE', TIMESTAMP '2026-12-19 00:00:00', TIMESTAMP '2026-12-19 00:00:00'),
('MOD-108', 'CAT-RESP',  'Oxygen Concentrator', 'OxyMed',        'Mini-5L-Pro',     'Continuous 5 LPM medical oxygen concentrator.',                            NULL, 6,  60,  180, 'ACTIVE', TIMESTAMP '2026-12-19 00:00:00', TIMESTAMP '2026-12-19 00:00:00');

-- 8 RENTAL_POOL assets, all cleared, calibrated, inspected, certified clean and in GOOD condition.
-- Next calibration date = last calibration + 180 days (beds and wheelchairs need no calibration).
INSERT INTO equipment_asset (asset_id, model_id, serial_number, ownership_type, current_hospital_id, location_label, pool_type, designated_reserve_hospital_id, operational_status, maintenance_status, calibration_status, inspection_status, sanitization_status, asset_condition, custody_status, maintenance_required, calibration_required, inspection_required, maintenance_interval_days, calibration_interval_days, purchase_date, purchase_cost, supplier_name, warranty_expiry_date, invoice_reference, last_maintenance_date, next_maintenance_date, last_calibration_date, next_calibration_date, last_inspection_date, last_sanitized_date, current_allocation_id, created_by, created_at, updated_at) VALUES
('EQ-DGN-000101', 'MOD-101', 'SN-2026-0101', 'CENTRAL_ORGANIZATION', 'HOSP-001', 'Radiology Department', 'RENTAL_POOL', NULL, 'AVAILABLE', 'CLEARED', 'VALID', 'PASSED', 'CERTIFIED_CLEAN', 'GOOD', 'HOSPITAL_CUSTODY', TRUE, TRUE,  TRUE, 90,  180,  DATE '2025-01-12', 4500000, 'Siemens Healthineers India', DATE '2030-01-12', 'INV-RENT-0101.pdf', DATE '2026-08-15', DATE '2027-02-15', DATE '2026-08-15', DATE '2026-08-15' + 180, NULL, DATE '2026-12-03', NULL, 'EMP-002', TIMESTAMP '2025-01-15 09:30:00', TIMESTAMP '2026-12-03 10:00:00'),
('EQ-RSP-000102', 'MOD-102', 'SN-2026-0204', 'CENTRAL_ORGANIZATION', 'HOSP-002', 'Intensive Care Unit',  'RENTAL_POOL', NULL, 'AVAILABLE', 'CLEARED', 'VALID', 'PASSED', 'CERTIFIED_CLEAN', 'GOOD', 'HOSPITAL_CUSTODY', TRUE, TRUE,  TRUE, 60,  180,  DATE '2025-03-18', 850000,  'Philips Respironics',        DATE '2029-03-18', 'INV-RENT-0102.pdf', DATE '2026-09-10', DATE '2027-03-10', DATE '2026-09-10', DATE '2026-09-10' + 180, NULL, DATE '2026-12-03', NULL, 'EMP-002', TIMESTAMP '2025-03-20 09:30:00', TIMESTAMP '2026-12-03 10:00:00'),
('EQ-DGN-000103', 'MOD-103', 'SN-2026-0312', 'CENTRAL_ORGANIZATION', 'HOSP-001', 'Cardiology',           'RENTAL_POOL', NULL, 'RESERVED',  'CLEARED', 'VALID', 'PASSED', 'CERTIFIED_CLEAN', 'GOOD', 'HOSPITAL_CUSTODY', TRUE, TRUE,  TRUE, 90,  180,  DATE '2025-05-22', 180000,  'GE Medical Systems',         DATE '2028-05-22', 'INV-RENT-0103.pdf', DATE '2026-10-01', DATE '2027-04-01', DATE '2026-10-01', DATE '2026-10-01' + 180, NULL, DATE '2026-12-03', NULL, 'EMP-002', TIMESTAMP '2025-05-25 09:30:00', TIMESTAMP '2026-12-17 11:00:00'),
('EQ-MOB-000104', 'MOD-104', 'SN-2026-0415', 'CENTRAL_ORGANIZATION', 'HOSP-002', 'Orthopedics & Rehab',  'RENTAL_POOL', NULL, 'AVAILABLE', 'CLEARED', 'VALID', 'PASSED', 'CERTIFIED_CLEAN', 'GOOD', 'HOSPITAL_CUSTODY', TRUE, FALSE, TRUE, 180, NULL, DATE '2025-07-04', 28000,   'Karma Mobility India',       DATE '2028-07-04', 'INV-RENT-0104.pdf', DATE '2026-10-20', DATE '2027-04-20', NULL,              NULL,                     NULL, DATE '2026-12-03', NULL, 'EMP-002', TIMESTAMP '2025-07-06 09:30:00', TIMESTAMP '2026-12-03 10:00:00'),
('EQ-PCR-000105', 'MOD-105', 'SN-2026-0508', 'CENTRAL_ORGANIZATION', 'HOSP-003', 'General Ward',         'RENTAL_POOL', NULL, 'AVAILABLE', 'CLEARED', 'VALID', 'PASSED', 'CERTIFIED_CLEAN', 'GOOD', 'HOSPITAL_CUSTODY', TRUE, FALSE, TRUE, 120, NULL, DATE '2025-02-14', 220000,  'Stryker India MedTech',      DATE '2030-02-14', 'INV-RENT-0105.pdf', DATE '2026-09-02', DATE '2027-03-02', NULL,              NULL,                     NULL, DATE '2026-12-03', NULL, 'EMP-002', TIMESTAMP '2025-02-16 09:30:00', TIMESTAMP '2026-12-03 10:00:00'),
('EQ-INF-000106', 'MOD-106', 'SN-2026-0619', 'CENTRAL_ORGANIZATION', 'HOSP-001', 'Oncology & ICU',       'RENTAL_POOL', NULL, 'AVAILABLE', 'CLEARED', 'VALID', 'PASSED', 'CERTIFIED_CLEAN', 'GOOD', 'HOSPITAL_CUSTODY', TRUE, TRUE,  TRUE, 90,  180,  DATE '2025-06-11', 95000,   'B. Braun Medical India',     DATE '2028-06-11', 'INV-RENT-0106.pdf', DATE '2026-10-12', DATE '2027-04-12', DATE '2026-10-12', DATE '2026-10-12' + 180, NULL, DATE '2026-12-03', NULL, 'EMP-002', TIMESTAMP '2025-06-13 09:30:00', TIMESTAMP '2026-12-03 10:00:00'),
('EQ-MON-000107', 'MOD-107', 'SN-2026-0722', 'CENTRAL_ORGANIZATION', 'HOSP-002', 'Emergency & Trauma',   'RENTAL_POOL', NULL, 'AVAILABLE', 'CLEARED', 'VALID', 'PASSED', 'CERTIFIED_CLEAN', 'GOOD', 'HOSPITAL_CUSTODY', TRUE, TRUE,  TRUE, 90,  180,  DATE '2025-04-28', 260000,  'Mindray Medical India',      DATE '2029-04-28', 'INV-RENT-0107.pdf', DATE '2026-11-12', DATE '2027-05-12', DATE '2026-11-12', DATE '2026-11-12' + 180, NULL, DATE '2026-12-03', NULL, 'EMP-002', TIMESTAMP '2025-04-30 09:30:00', TIMESTAMP '2026-12-03 10:00:00'),
('EQ-RSP-000108', 'MOD-108', 'SN-2026-0830', 'CENTRAL_ORGANIZATION', 'HOSP-003', 'Pulmonology',          'RENTAL_POOL', NULL, 'AVAILABLE', 'CLEARED', 'VALID', 'PASSED', 'CERTIFIED_CLEAN', 'GOOD', 'HOSPITAL_CUSTODY', TRUE, TRUE,  TRUE, 60,  180,  DATE '2025-08-19', 68000,   'OxyMed Healthcare',          DATE '2028-08-19', 'INV-RENT-0108.pdf', DATE '2026-11-01', DATE '2027-05-01', DATE '2026-11-01', DATE '2026-11-01' + 180, NULL, DATE '2026-12-03', NULL, 'EMP-002', TIMESTAMP '2025-08-21 09:30:00', TIMESTAMP '2026-12-03 10:00:00');

-- History: registered (all 8) + reserved (the ECG machine). Ids come from the sequence, so they never clash.
INSERT INTO asset_history (history_id, asset_id, event_type, from_hospital_id, to_hospital_id, reference_id, notes, performed_by, event_at)
SELECT 'HIST-' || LPAD(nextval('history_id_seq')::text, 6, '0'), asset_id, 'ASSET_REGISTERED', NULL, current_hospital_id,
       invoice_reference, 'Registered (RENTAL_POOL) at ' || current_hospital_id, 'EMP-002', created_at
FROM equipment_asset
WHERE asset_id IN ('EQ-DGN-000101', 'EQ-RSP-000102', 'EQ-DGN-000103', 'EQ-MOB-000104',
                   'EQ-PCR-000105', 'EQ-INF-000106', 'EQ-MON-000107', 'EQ-RSP-000108')
ORDER BY asset_id;

INSERT INTO asset_history (history_id, asset_id, event_type, from_hospital_id, to_hospital_id, reference_id, notes, performed_by, event_at) VALUES
('HIST-' || LPAD(nextval('history_id_seq')::text, 6, '0'), 'EQ-DGN-000103', 'RENTAL_RESERVED', 'HOSP-001', 'HOSP-001', 'RR-000001', 'Reserved for rental request RR-000001', 'EXT-DEMO-01', TIMESTAMP '2026-12-17 11:00:00');

-- Move the number generators past the reserved block (GREATEST keeps a sequence that is already further).
SELECT setval('model_id_seq', GREATEST((SELECT last_value FROM model_id_seq), 108));
SELECT setval('asset_number_seq', GREATEST((SELECT last_value FROM asset_number_seq), 108));
