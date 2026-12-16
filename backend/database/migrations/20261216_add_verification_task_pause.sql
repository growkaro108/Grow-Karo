ALTER TABLE verification_tasks
    ADD COLUMN IF NOT EXISTS is_paused boolean NOT NULL DEFAULT false;
