-- Runs only inside a newly created ducky_it_ schema, never in production.
-- DatabaseFixture inserts three verified accounts with freshly generated password hashes.
INSERT INTO wallets(account_id,balance) SELECT id,1000000 FROM users WHERE role='USER';
