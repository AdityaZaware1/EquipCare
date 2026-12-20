-- =====================================================================
-- maintenance-service: V2 - Phase 8 (form validation rules).
-- Never edit V1. This file only CLEANS existing data, so it matches the new rule:
--   phone = exactly 10 digits, first digit 6-9, stored without +91, spaces or dashes
-- Step 1: keep only the digits      '+91 98480 10004' -> '919848010004'
-- Step 2: drop a leading 91         '919848010004'    -> '9848010004'
-- Step 3: a value that still breaks the rule gets the fixed demo mobile number 9000000000.
--         (The demo tickets have no contact phone, so this only touches tickets raised by hand.)
-- =====================================================================
UPDATE maintenance_ticket SET contact_phone = regexp_replace(contact_phone, '[^0-9]', '', 'g')
WHERE contact_phone IS NOT NULL;

UPDATE maintenance_ticket SET contact_phone = substring(contact_phone FROM 3)
WHERE length(contact_phone) = 12 AND contact_phone LIKE '91%';

UPDATE maintenance_ticket SET contact_phone = NULL
WHERE contact_phone = '';

UPDATE maintenance_ticket SET contact_phone = '9000000000'
WHERE contact_phone IS NOT NULL AND contact_phone !~ '^[6-9][0-9]{9}$';
