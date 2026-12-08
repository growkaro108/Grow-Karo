CREATE TABLE IF NOT EXISTS verification_tasks (
    id varchar(36) PRIMARY KEY,
    category varchar(50) NOT NULL,
    scope_type varchar(20) NOT NULL CHECK (scope_type IN ('SCHEME', 'CATEGORY')),
    scope_value varchar(100) NOT NULL,
    scope_label varchar(255) NOT NULL,
    deposit_from_date date,
    deposit_to_date date,
    assignee_id varchar(36) NOT NULL REFERENCES employees(id),
    priority varchar(20) NOT NULL CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH')),
    due_date date NOT NULL,
    instructions text NOT NULL,
    created_by varchar(36) NOT NULL,
    created_at timestamp without time zone NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_verification_tasks_assignee
    ON verification_tasks (assignee_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_verification_tasks_scope
    ON verification_tasks (scope_type, scope_value);

CREATE TABLE IF NOT EXISTS verification_task_records (
    id varchar(36) PRIMARY KEY,
    task_id varchar(36) NOT NULL REFERENCES verification_tasks(id),
    source_type varchar(20) NOT NULL CHECK (source_type IN ('ENROLLMENT', 'DEPOSIT')),
    source_record_id varchar(100) NOT NULL,
    source_parent_id varchar(100) NOT NULL REFERENCES user_schemes(user_scheme_id),
    snapshot_scheme_id varchar(100) NOT NULL,
    snapshot_scheme_name varchar(255) NOT NULL,
    snapshot_category varchar(100) NOT NULL,
    state varchar(20) NOT NULL CHECK (state IN ('UNVERIFIED', 'VERIFIED', 'FLAGGED', 'RESOLVED', 'REVERIFY')),
    reason_code varchar(60),
    remarks varchar(2000),
    resolution_remarks varchar(2000),
    proof_url varchar(500),
    updated_by varchar(36),
    created_at timestamp without time zone NOT NULL,
    updated_at timestamp without time zone NOT NULL,
    version bigint NOT NULL DEFAULT 0,
    CONSTRAINT uq_verification_task_source UNIQUE (task_id, source_type, source_record_id)
);

CREATE INDEX IF NOT EXISTS idx_verification_task_records_task_state
    ON verification_task_records (task_id, state);
CREATE INDEX IF NOT EXISTS idx_verification_task_records_source
    ON verification_task_records (source_type, source_record_id);

CREATE TABLE IF NOT EXISTS verification_task_audit (
    id varchar(36) PRIMARY KEY,
    task_id varchar(36) NOT NULL REFERENCES verification_tasks(id),
    task_record_id varchar(36) NOT NULL REFERENCES verification_task_records(id),
    action_type varchar(30) NOT NULL,
    performed_by varchar(36) NOT NULL,
    role varchar(20) NOT NULL,
    occurred_at timestamp without time zone NOT NULL,
    reason_code varchar(60),
    remarks varchar(2000),
    previous_value text,
    updated_value text
);

CREATE INDEX IF NOT EXISTS idx_verification_task_audit_task
    ON verification_task_audit (task_id, occurred_at DESC);
CREATE INDEX IF NOT EXISTS idx_verification_task_audit_record
    ON verification_task_audit (task_record_id, occurred_at DESC);

CREATE OR REPLACE FUNCTION prevent_verification_task_audit_mutation()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'verification_task_audit is append-only';
END;
$$;

DROP TRIGGER IF EXISTS trg_verification_task_audit_immutable ON verification_task_audit;
CREATE TRIGGER trg_verification_task_audit_immutable
    BEFORE UPDATE OR DELETE ON verification_task_audit
    FOR EACH ROW EXECUTE FUNCTION prevent_verification_task_audit_mutation();
