-- =====================================================================
-- EquipCare - STEP 2 of 2: create one SCHEMA per microservice.
--
-- IMPORTANT: run this while connected to the "equipcare" database
-- (not the "postgres" database).
--
-- In pgAdmin:
--   1. Refresh "Databases", right-click "equipcare" -> Query Tool.
--   2. Paste this file and press F5 (Execute).
--
-- Or in a terminal:
--   psql -U postgres -d equipcare -f 02-create-schemas.sql
--
-- A schema is like a folder of tables inside the database.
-- Each service only creates and uses tables in ITS OWN schema:
--
--   auth         -> auth-service         (users, renter profiles)
--   org          -> org-service          (hospitals, roles, settings, notifications, audit logs)
--   inventory    -> inventory-service    (equipment, requests, allocations, transfers)
--   maintenance  -> maintenance-service  (maintenance, calibration, inspection, sanitization)
--   logistics    -> logistics-service    (rental deliveries, OTP, drivers)
--   rental       -> rental-service       (catalog, rentals, returns)
--
-- The TABLES are NOT created here. Each service creates its own tables
-- with Flyway migration files (V1__..., V2__...) when it starts.
-- =====================================================================

CREATE SCHEMA IF NOT EXISTS auth;
CREATE SCHEMA IF NOT EXISTS org;
CREATE SCHEMA IF NOT EXISTS inventory;
CREATE SCHEMA IF NOT EXISTS maintenance;
CREATE SCHEMA IF NOT EXISTS logistics;
CREATE SCHEMA IF NOT EXISTS rental;
