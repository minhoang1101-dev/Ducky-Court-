-- Manual cleanup only, after backup and dependency review. No CASCADE.
BEGIN;
SET LOCAL search_path TO ducky_booking;
SET LOCAL lock_timeout = '5s';
SET LOCAL statement_timeout = '30s';
-- Preserve any administrator wallet with money or activity for manual investigation.
DELETE FROM wallets w USING users u
WHERE w.account_id=u.id AND u.role='ADMIN' AND w.balance=0 AND w.reserved=0
  AND NOT EXISTS (SELECT 1 FROM wallet_transactions t WHERE t.account_id=u.id)
  AND NOT EXISTS (SELECT 1 FROM topup_requests t WHERE t.account_id=u.id)
  AND NOT EXISTS (SELECT 1 FROM withdrawal_requests t WHERE t.account_id=u.id)
  AND NOT EXISTS (SELECT 1 FROM bookings b WHERE b.account_id=u.id);
-- Do not drop the legacy account table if it has acquired real records.
DO $$ BEGIN
  IF to_regclass('public.accounts') IS NOT NULL THEN
    IF EXISTS (SELECT 1 FROM public.accounts) THEN
      RAISE EXCEPTION 'public.accounts is not empty; manual review required';
    END IF;
    DROP TABLE public.accounts;
  END IF;
END $$;
DROP TABLE IF EXISTS public.playing_with_neon;
COMMIT;
