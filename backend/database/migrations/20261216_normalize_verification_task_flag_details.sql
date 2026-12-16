CREATE TABLE IF NOT EXISTS verification_task_flag_details (
    id varchar(36) PRIMARY KEY,
    task_record_id varchar(36) NOT NULL UNIQUE
        REFERENCES verification_task_records(id),
    reason_code varchar(60) NOT NULL,
    remarks varchar(2000) NOT NULL,
    proof_url varchar(500),
    created_at timestamp without time zone NOT NULL,
    updated_at timestamp without time zone NOT NULL
);

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_name = 'verification_task_records' AND column_name = 'reason_code'
    ) THEN
        INSERT INTO verification_task_flag_details (
            id, task_record_id, reason_code, remarks, proof_url, created_at, updated_at
        )
        SELECT gen_random_uuid()::text,
               id,
               reason_code,
               COALESCE(remarks, ''),
               proof_url,
               updated_at,
               updated_at
        FROM verification_task_records
        WHERE reason_code IS NOT NULL
        ON CONFLICT (task_record_id) DO NOTHING;

        ALTER TABLE verification_task_records
            DROP COLUMN IF EXISTS reason_code,
            DROP COLUMN IF EXISTS remarks,
            DROP COLUMN IF EXISTS proof_url;
    END IF;
END;
$$;
