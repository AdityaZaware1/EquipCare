-- =====================================================================
-- auth-service: V3 - Phase 8 (form validation rules).
-- Never edit V1/V2. This file only CLEANS existing data, so it matches the new rules:
--   phone = exactly 10 digits, first digit 6-9, stored without +91, spaces or dashes
--   email = lower case
-- Step 1: keep only the digits      '+91-98480-10001' -> '919848010001'
-- Step 2: drop a leading 91         '919848010001'    -> '9848010001'
-- Step 3: a value that still breaks the rule gets the fixed demo mobile number 9000000000.
--         (All seeded demo users already become valid after steps 1 and 2.)
-- =====================================================================

-- ---- app_user.phone_number ----
UPDATE app_user SET phone_number = regexp_replace(phone_number, '[^0-9]', '', 'g')
WHERE phone_number IS NOT NULL;

UPDATE app_user SET phone_number = substring(phone_number FROM 3)
WHERE length(phone_number) = 12 AND phone_number LIKE '91%';

UPDATE app_user SET phone_number = NULL
WHERE phone_number = '';

UPDATE app_user SET phone_number = '9000000000'
WHERE phone_number IS NOT NULL AND phone_number !~ '^[6-9][0-9]{9}$';

-- ---- renter_profile.alternate_phone (seed: EXT-DEMO-01 '+91 9876543211' -> '9876543211') ----
UPDATE renter_profile SET alternate_phone = regexp_replace(alternate_phone, '[^0-9]', '', 'g')
WHERE alternate_phone IS NOT NULL;

UPDATE renter_profile SET alternate_phone = substring(alternate_phone FROM 3)
WHERE length(alternate_phone) = 12 AND alternate_phone LIKE '91%';

UPDATE renter_profile SET alternate_phone = NULL
WHERE alternate_phone = '';

UPDATE renter_profile SET alternate_phone = '9000000000'
WHERE alternate_phone IS NOT NULL AND alternate_phone !~ '^[6-9][0-9]{9}$';

-- ---- app_user.email: always lower case, no spaces ----
UPDATE app_user SET email = lower(trim(email))
WHERE email <> lower(trim(email));
