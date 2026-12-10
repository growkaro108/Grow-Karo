ALTER TABLE verification_tasks
    ADD COLUMN IF NOT EXISTS deposit_from_date date,
    ADD COLUMN IF NOT EXISTS deposit_to_date date;

  ALTER TABLE notifications
DROP CONSTRAINT notifications_action_type_check;


ALTER TABLE notifications
ADD CONSTRAINT notifications_action_type_check
CHECK (action_type IN (
    'FUND_TRANSFER_INITIATED',
        'FUND_TRANSFER_COMPLETED',
        'PAYMENT_FAILED',
        'WITHDRAWAL_REQUESTED',
        'WITHDRAWAL_APPROVED',
        'WITHDRAWAL_REJECTED',
        'WITHDRAWAL_DISBURSED',
        'INVESTMENT_CONFIRMED',
        'PROFIT_CREDITED',
        'SCHEME_MATURITY_REMINDER',
        'SCHEME_MATURED',
        'SCHEME_REINVESTED',
        'KYC_SUBMITTED',
        'KYC_APPROVED',
        'KYC_REJECTED',
        'BANK_DETAILS_UPDATED',
        'REMITTER_ONBOARDED',
        'ALLOCATION_LIMIT_UPDATED',
        'LOW_ALLOCATION_BALANCE',
        'SETTLEMENT_SUBMITTED',
        'LOGIN',
        'PASSWORD_CHANGED',
        'SYSTEM_ALERT',
        'ISSUE_REPLIED',
        'ISSUE_RESOLVED',
        'TASK_FLAGGED',
        'TASK_RESOLVED',
        'INFO'
));

ALTER TABLE notifications_aud
DROP CONSTRAINT notifications_aud_action_type_check;

ALTER TABLE notifications_aud
ADD CONSTRAINT notifications_aud_action_type_check
CHECK (action_type IN (
    'FUND_TRANSFER_INITIATED',
        'FUND_TRANSFER_COMPLETED',
        'PAYMENT_FAILED',
        'WITHDRAWAL_REQUESTED',
        'WITHDRAWAL_APPROVED',
        'WITHDRAWAL_REJECTED',
        'WITHDRAWAL_DISBURSED',
        'INVESTMENT_CONFIRMED',
        'PROFIT_CREDITED',
        'SCHEME_MATURITY_REMINDER',
        'SCHEME_MATURED',
        'SCHEME_REINVESTED',
        'KYC_SUBMITTED',
        'KYC_APPROVED',
        'KYC_REJECTED',
        'BANK_DETAILS_UPDATED',
        'REMITTER_ONBOARDED',
        'ALLOCATION_LIMIT_UPDATED',
        'LOW_ALLOCATION_BALANCE',
        'SETTLEMENT_SUBMITTED',
        'LOGIN',
        'PASSWORD_CHANGED',
        'SYSTEM_ALERT',
        'ISSUE_REPLIED',
        'ISSUE_RESOLVED',
        'TASK_FLAGGED',
        'TASK_RESOLVED',
        'INFO'
));

ALTER TABLE notifications
DROP CONSTRAINT IF EXISTS notifications_receiver_type_check;

ALTER TABLE notifications
ADD CONSTRAINT notifications_receiver_type_check
CHECK (receiver_type IN (
    'Remitter', 'User', 'Admin', 'Employee'
));

ALTER TABLE notifications_aud
DROP CONSTRAINT IF EXISTS notifications_aud_receiver_type_check;

ALTER TABLE notifications_aud
ADD CONSTRAINT notifications_aud_receiver_type_check
CHECK (receiver_type IN (
    'Remitter', 'User', 'Admin', 'Employee'
));

UPDATE public.schemes
SET scheme_category = UPPER(scheme_category);