-- Run once in the selected application schema. Never drops existing tables.
CREATE TABLE IF NOT EXISTS users (
 id text PRIMARY KEY, full_name varchar(120) NOT NULL, email varchar(254) NOT NULL UNIQUE,
 phone varchar(30), password_hash text NOT NULL, role varchar(10) NOT NULL CHECK(role IN ('USER','ADMIN')),
 verified boolean NOT NULL DEFAULT false, created_at timestamptz NOT NULL DEFAULT now()
);
CREATE TABLE IF NOT EXISTS email_verifications (
 id text PRIMARY KEY, account_id text NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
 code_hash text NOT NULL, expires_at timestamptz NOT NULL, last_sent_at timestamptz NOT NULL,
 attempts integer NOT NULL DEFAULT 0, sends integer NOT NULL DEFAULT 1
);
CREATE TABLE IF NOT EXISTS courts (id text PRIMARY KEY, code varchar(20) NOT NULL UNIQUE, name varchar(120) NOT NULL, active boolean NOT NULL DEFAULT true);
CREATE TABLE IF NOT EXISTS wallets (
 account_id text PRIMARY KEY REFERENCES users(id), balance bigint NOT NULL DEFAULT 0, reserved bigint NOT NULL DEFAULT 0,
 CHECK(balance>=0 AND reserved>=0 AND reserved<=balance)
);
CREATE TABLE IF NOT EXISTS bookings (
 id text PRIMARY KEY, public_id text NOT NULL UNIQUE, account_id text NOT NULL REFERENCES users(id), court_id text NOT NULL REFERENCES courts(id),
 play_date date NOT NULL, start_hour integer NOT NULL CHECK(start_hour>=6 AND start_hour<21),
 duration integer NOT NULL CHECK(duration>0 AND duration<=15), hourly_price bigint NOT NULL CHECK(hourly_price>0), total bigint NOT NULL CHECK(total>0),
 status varchar(12) NOT NULL CHECK(status IN('PENDING','PAID','CANCELLED')),
 created_at timestamptz NOT NULL DEFAULT now(), expires_at timestamptz NOT NULL, paid_at timestamptz,
 request_key text, cancel_reason text, CHECK(start_hour+duration<=21), CHECK(total=hourly_price*duration),
 CHECK((status='PAID')=(paid_at IS NOT NULL)), UNIQUE(account_id,request_key)
);
CREATE TABLE IF NOT EXISTS booking_slots (
 booking_id text NOT NULL REFERENCES bookings(id), court_id text NOT NULL REFERENCES courts(id), play_date date NOT NULL, start_hour integer NOT NULL CHECK(start_hour>=6 AND start_hour<21),
 PRIMARY KEY(court_id,play_date,start_hour), UNIQUE(booking_id,start_hour)
);
CREATE TABLE IF NOT EXISTS topup_requests (
 id text PRIMARY KEY, code text NOT NULL UNIQUE, account_id text NOT NULL REFERENCES users(id), amount bigint NOT NULL CHECK(amount>0),
 status varchar(12) NOT NULL DEFAULT 'PENDING' CHECK(status IN('PENDING','PROCESSED')), created_at timestamptz NOT NULL DEFAULT now(),
 expires_at timestamptz NOT NULL, reported_at timestamptz, processed_at timestamptz, processed_by text REFERENCES users(id), request_key text,
 UNIQUE(account_id,request_key)
);
CREATE TABLE IF NOT EXISTS withdrawal_requests (
 id text PRIMARY KEY, code text NOT NULL UNIQUE, account_id text NOT NULL REFERENCES users(id), amount bigint NOT NULL CHECK(amount>0),
 bank_code varchar(40) NOT NULL, account_number varchar(34) NOT NULL, account_name varchar(160) NOT NULL,
 status varchar(12) NOT NULL DEFAULT 'PENDING' CHECK(status IN('PENDING','COMPLETED','REJECTED')), created_at timestamptz NOT NULL DEFAULT now(),
 processed_at timestamptz, processed_by text REFERENCES users(id), reason text, request_key text, UNIQUE(account_id,request_key)
);
CREATE TABLE IF NOT EXISTS wallet_transactions (
 id text PRIMARY KEY, account_id text NOT NULL REFERENCES users(id), type varchar(40) NOT NULL, label text NOT NULL, amount bigint NOT NULL,
 delta_balance bigint NOT NULL, delta_reserved bigint NOT NULL DEFAULT 0, reference text NOT NULL, created_at timestamptz NOT NULL DEFAULT now(),
 actor_id text REFERENCES users(id), reason text, request_key text UNIQUE, UNIQUE(type,reference)
);
CREATE TABLE IF NOT EXISTS tickets (
 id text PRIMARY KEY, booking_id text NOT NULL UNIQUE REFERENCES bookings(id), token text NOT NULL UNIQUE, created_at timestamptz NOT NULL DEFAULT now(),
 scan_count integer NOT NULL DEFAULT 0, last_scanned_at timestamptz
);


-- Password reset uses separate OTPs and server-side session revocation.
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
