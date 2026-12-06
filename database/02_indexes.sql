CREATE INDEX IF NOT EXISTS bookings_owner_created ON bookings(account_id,created_at DESC);
CREATE INDEX IF NOT EXISTS bookings_pending_expiry ON bookings(expires_at) WHERE status='PENDING';
CREATE INDEX IF NOT EXISTS topups_pending_expiry ON topup_requests(expires_at) WHERE status='PENDING';
CREATE INDEX IF NOT EXISTS transactions_owner_created ON wallet_transactions(account_id,created_at DESC);
CREATE INDEX IF NOT EXISTS withdrawals_owner_created ON withdrawal_requests(account_id,created_at DESC);

