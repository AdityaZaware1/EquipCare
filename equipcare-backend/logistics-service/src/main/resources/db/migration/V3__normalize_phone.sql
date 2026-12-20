-- =====================================================================
-- logistics-service: V3 - Phase 8 (form validation rules).
-- Never edit V1/V2. This file only CLEANS existing data, so it matches the new rule:
--   phone = exactly 10 digits, first digit 6-9, stored without +91, spaces or dashes
-- Step 1: keep only the digits      '+91 9822011001' -> '919822011001'
-- Step 2: drop a leading 91         '919822011001'   -> '9822011001'
-- Step 3: a value that still breaks the rule gets the fixed demo mobile number 9000000000.
--         (All seeded demo drivers DP-001..DP-004 already become valid after steps 1 and 2.)
-- The column is NOT NULL, so an empty value also gets the demo number.
-- =====================================================================
UPDATE delivery_personnel SET phone = regexp_replace(phone, '[^0-9]', '', 'g');

UPDATE delivery_personnel SET phone = substring(phone FROM 3)
WHERE length(phone) = 12 AND phone LIKE '91%';

UPDATE delivery_personnel SET phone = '9000000000'
WHERE phone !~ '^[6-9][0-9]{9}$';
