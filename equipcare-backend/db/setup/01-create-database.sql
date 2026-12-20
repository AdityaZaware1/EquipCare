-- =====================================================================
-- EquipCare - STEP 1 of 2: create the database.
--
-- Run this ONCE, after installing PostgreSQL 16 on Windows.
--
-- In pgAdmin:
--   1. Connect to your server (user "postgres", the password you chose at install).
--   2. Right-click the "postgres" database -> Query Tool.
--   3. Paste this file and press F5 (Execute).
--
-- Or in a terminal:
--   psql -U postgres -f 01-create-database.sql
-- =====================================================================

CREATE DATABASE equipcare;
