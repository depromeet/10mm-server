BEGIN;
SET LOCAL lock_timeout = '5s';

UPDATE member
SET profile_image_url = 'https://image.tenmm.app'
    || substring(profile_image_url FROM length('https://image.10mm.site') + 1)
WHERE profile_image_url LIKE 'https://image.10mm.site/%';

UPDATE mission_record
SET image_url = 'https://image.tenmm.app'
    || substring(image_url FROM length('https://image.10mm.site') + 1)
WHERE image_url LIKE 'https://image.10mm.site/%';

COMMIT;
