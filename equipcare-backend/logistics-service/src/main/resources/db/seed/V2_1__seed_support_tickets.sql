-- =====================================================================
-- logistics-service: DEMO DATA for Phase 7 support tickets.
--
-- All three use the seeded delivery DLV-000001 (job LJ-000001, rental RNT-000101, Patient Monitor of
-- HOSP-002, renter EXT-DEMO-01, driver DP-001), because it is the only seeded delivery:
--   ST-000001  OPEN         OTP_ISSUE  raised by the renter
--   ST-000002  IN_PROGRESS  DELAY      raised by Logistics, taken by the logistics user EMP-009 (Karthik Reddy)
--   ST-000003  RESOLVED     DAMAGE     raised by Logistics, resolved
-- No OTP values or hashes are stored in tickets.
-- =====================================================================

INSERT INTO support_ticket (ticket_id, delivery_id, job_id, rental_id, equipment_name, hospital_id, renter_id, category, priority, status, source, subject, description, raised_by_user_id, raised_by_name, assigned_to_user_id, assigned_to_name, resolution_notes, resolved_by, resolved_at, created_at, updated_at) VALUES
('ST-000001', 'DLV-000001', 'LJ-000001', 'RNT-000101', 'Patient Monitor', 'HOSP-002', 'EXT-DEMO-01', 'OTP_ISSUE', 'HIGH', 'OPEN', 'RENTER',
 'OTP message arrived late', 'The handover OTP reached me only after the driver had called twice. Please check the notification delay.',
 'EXT-DEMO-01', 'Horizon Partner Clinic (Preview)', NULL, NULL, NULL, NULL, NULL, TIMESTAMP '2026-12-15 17:00:00', TIMESTAMP '2026-12-15 17:00:00'),
('ST-000002', 'DLV-000001', 'LJ-000001', 'RNT-000101', 'Patient Monitor', 'HOSP-002', 'EXT-DEMO-01', 'DELAY', 'NORMAL', 'IN_PROGRESS', 'LOGISTICS',
 'Delivery reached 30 minutes late', 'Heavy traffic on the Pune ring road. Reviewing the route plan for this area.',
 'EMP-009', 'Karthik Reddy', 'EMP-009', 'Karthik Reddy', NULL, NULL, NULL, TIMESTAMP '2026-12-15 18:00:00', TIMESTAMP '2026-12-16 10:00:00'),
('ST-000003', 'DLV-000001', 'LJ-000001', 'RNT-000101', 'Patient Monitor', 'HOSP-002', 'EXT-DEMO-01', 'DAMAGE', 'LOW', 'RESOLVED', 'LOGISTICS',
 'Outer carton dented', 'The outer carton was dented on arrival. The monitor itself was checked and works.',
 'EMP-009', 'Karthik Reddy', 'EMP-009', 'Karthik Reddy', 'Packaging replaced for the next trip. No damage to the device.', 'EMP-009',
 TIMESTAMP '2026-12-16 12:00:00', TIMESTAMP '2026-12-15 16:45:00', TIMESTAMP '2026-12-16 12:00:00');

-- Next ticket: ST-000004.
SELECT setval('support_ticket_id_seq', 3);
