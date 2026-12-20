-- =====================================================================
-- org-service: V2 - Phase 8 (form validation rules).
-- Never edit V1. This file only CLEANS existing data, so it matches the new rules:
--   phone = exactly 10 digits, first digit 6-9, stored without +91, spaces or dashes
--   email = lower case
-- Step 1: keep only the digits      '+91-40-5550-0101' -> '914055500101'
-- Step 2: drop a leading 91         '914055500101'     -> '4055500101'
-- Step 3: the demo hospitals had LANDLINE numbers (they start with 4), which are not
--         mobile numbers. Each one gets a fixed demo mobile number, one row at a time.
-- Step 4: any other value that still breaks the rule gets the demo number 9000000000.
-- =====================================================================

-- ---- Step 1 and 2 ----
UPDATE hospital SET contact_phone = regexp_replace(contact_phone, '[^0-9]', '', 'g')
WHERE contact_phone IS NOT NULL;

UPDATE hospital SET contact_phone = substring(contact_phone FROM 3)
WHERE length(contact_phone) = 12 AND contact_phone LIKE '91%';

UPDATE hospital SET contact_phone = NULL
WHERE contact_phone = '';

-- ---- Step 3: demo hospitals (only if the number is still not a valid mobile number) ----
UPDATE hospital SET contact_phone = '9848050101'
WHERE hospital_id = 'HOSP-001' AND contact_phone !~ '^[6-9][0-9]{9}$';

UPDATE hospital SET contact_phone = '9848050202'
WHERE hospital_id = 'HOSP-002' AND contact_phone !~ '^[6-9][0-9]{9}$';

UPDATE hospital SET contact_phone = '9848050303'
WHERE hospital_id = 'HOSP-003' AND contact_phone !~ '^[6-9][0-9]{9}$';

UPDATE hospital SET contact_phone = '9848050404'
WHERE hospital_id = 'HOSP-004' AND contact_phone !~ '^[6-9][0-9]{9}$';

-- ---- Step 4: any other hospital added by hand ----
UPDATE hospital SET contact_phone = '9000000000'
WHERE contact_phone IS NOT NULL AND contact_phone !~ '^[6-9][0-9]{9}$';

-- ---- hospital.email: always lower case, no spaces ----
UPDATE hospital SET email = lower(trim(email))
WHERE email IS NOT NULL AND email <> lower(trim(email));
