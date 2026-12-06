# Password reset (006)
Run preflight SELECTs in 006_password_reset.sql first, with search_path set to the application's DATABASE_SCHEMA. Run its BEGIN/COMMIT block only after reviewing the branch, database and schema. No application startup executes migrations automatically.

Adds users.auth_version (existing users start at 0), password_resets and password_reset_limits with expiry indexes. Does not alter existing passwords, roles, verification flags, balances, bookings, registration OTPs or transactions. Re-running the migration is safe for the expected schema.

Deploy the application only after applying this migration. Old sessions lacking authVersion will need to log in again. A reset increments only that USER's version. ADMIN cannot use reset. No production migration or deployment was performed by this change.

The normal cleanup job removes expired reset state and rate buckets idle for more than one day. It does not delete user accounts. See README.md for provider configuration, reverse-proxy IP handling and manual acceptance checks.

# Legacy cleanup (007 and 008)
Migration 005 is historical and only relaxed a legacy requirement. Migration 007 now removes that unused column completely. Keep historical migration names for audit and upgrade compatibility; they are not application dependencies.

007 and 008 explicitly select ducky_booking inside the transaction. For a different installation, review and change that schema before running. Back up affected legacy values and demo rows first. Neither migration uses CASCADE.

008 removes public.accounts only if empty, removes the Neon tutorial table, and deletes only zero-balance administrator wallets without bookings, topups, withdrawals or ledger history. Nonzero/used wallets remain for manual review. It does not delete administrator accounts or change their credentials.
