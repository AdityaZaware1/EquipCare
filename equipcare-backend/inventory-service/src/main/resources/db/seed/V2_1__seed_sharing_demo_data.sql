-- =====================================================================
-- inventory-service: DEMO DATA for the sharing workflow (Phase 3).
-- The prototype files equipment-requests.json, allocations.json and transfers.json are empty,
-- so we only add 2 open requests to make the screens not empty.
--
--   REQ-000001  HOSP-002 asks for 1 x MOD-002 (URGENT).
--               Eligible stock: EQ-VNT-000009 at HOSP-001 (no reserve rule for MOD-002 there).
--   REQ-000002  HOSP-003 asks for 2 x MOD-001 (HIGH).
--               Eligible stock: EQ-VNT-000008 (central), EQ-VNT-000003 (HOSP-001, reserve allows 1),
--               EQ-VNT-000006 (HOSP-002, but its reserve allows 0).
-- =====================================================================

INSERT INTO equipment_request (request_id, hospital_id, requested_by, model_id, category_id, quantity, fulfilled_quantity, priority, purpose, required_by, special_specifications, notes, status, decision_notes, decided_by, decided_at, created_at, updated_at) VALUES
('REQ-000001', 'HOSP-002', 'EMP-005', 'MOD-002', 'CAT-CRIT', 1, 0, 'URGENT', 'Surge in ICU admissions; one transport ventilator needed for inter-ward transfers.', DATE '2026-12-21', 'Integrated capnography preferred', NULL, 'PENDING', NULL, NULL, NULL, TIMESTAMP '2026-12-18 09:15:00', TIMESTAMP '2026-12-18 09:15:00'),
('REQ-000002', 'HOSP-003', 'EMP-006', 'MOD-001', 'CAT-CRIT', 2, 0, 'HIGH', 'Own ventilator is out for calibration; two units needed for the new ICU wing.', DATE '2026-12-23', NULL, 'Please deliver before the weekend if possible.', 'PENDING', NULL, NULL, NULL, TIMESTAMP '2026-12-18 11:40:00', TIMESTAMP '2026-12-18 11:40:00');

-- The next new request gets REQ-000003.
SELECT setval('request_id_seq', 2);
