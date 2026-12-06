-- Approved cleanup: back up legacy values before applying. No CASCADE.
-- Select the intended application schema INSIDE this transaction.
BEGIN;
SET LOCAL search_path TO ducky_booking;
SET LOCAL lock_timeout = '5s';
SET LOCAL statement_timeout = '30s';
ALTER TABLE users DROP COLUMN IF EXISTS student_id;
COMMIT;
