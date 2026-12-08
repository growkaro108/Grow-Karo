ALTER TABLE user_scheme_daily_deposits
    ADD COLUMN IF NOT EXISTS deposit_id varchar(36),
    ADD COLUMN IF NOT EXISTS payment_mode varchar(30),
    ADD COLUMN IF NOT EXISTS transaction_reference varchar(100),
    ADD COLUMN IF NOT EXISTS proof_url varchar(500),
    ADD COLUMN IF NOT EXISTS is_accepted boolean NOT NULL DEFAULT true;

UPDATE user_scheme_daily_deposits
SET deposit_id = gen_random_uuid()::text
WHERE deposit_id IS NULL;

ALTER TABLE user_scheme_daily_deposits
    ALTER COLUMN deposit_id SET NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_user_scheme_daily_deposit_id
    ON user_scheme_daily_deposits (deposit_id);
