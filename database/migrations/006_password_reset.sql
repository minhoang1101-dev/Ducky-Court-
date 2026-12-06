-- MANUAL ONLY. Select the application's DATABASE_SCHEMA before executing.
-- Preflight (inspect results first; do not assume the schema is public):
SELECT current_database(), current_schema();
SELECT column_name, data_type FROM information_schema.columns
 WHERE table_schema=current_schema() AND table_name='users';
-- Additive/idempotent; no accounts, balances, transactions or bookings are removed.
BEGIN;
SET LOCAL lock_timeout = '5s';
SET LOCAL statement_timeout = '30s';
ALTER TABLE users ADD COLUMN IF NOT EXISTS auth_version bigint NOT NULL DEFAULT 0;
CREATE TABLE IF NOT EXISTS password_resets (
 account_id text PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
 challenge_id text NOT NULL UNIQUE, code_hash text,
 expires_at timestamptz NOT NULL, attempts integer NOT NULL DEFAULT 0 CHECK (attempts BETWEEN 0 AND 5),
 grant_hash text, grant_expires_at timestamptz,
 CHECK ((grant_hash IS NULL) = (grant_expires_at IS NULL)),
 CHECK (code_hash IS NULL OR grant_hash IS NULL)
);
CREATE TABLE IF NOT EXISTS password_reset_limits (
 bucket_key text PRIMARY KEY, window_start timestamptz NOT NULL,
 requests integer NOT NULL CHECK (requests > 0), last_request timestamptz NOT NULL
);
CREATE INDEX IF NOT EXISTS password_resets_expiry ON password_resets(expires_at);
CREATE INDEX IF NOT EXISTS password_reset_limits_expiry ON password_reset_limits(last_request);
COMMIT;
-- Verify:
SELECT to_regclass('password_resets'), to_regclass('password_reset_limits');
SELECT column_name FROM information_schema.columns
 WHERE table_schema=current_schema() AND table_name='users' AND column_name='auth_version';
