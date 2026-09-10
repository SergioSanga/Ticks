-- Compatibility with databases created before TaskAssigneeEntity extended Audit.
-- Hibernate ddl-auto=update leaves the old NOT NULL column in place.
-- Keep historical values and support both old and new application versions.
BEGIN;
SET LOCAL lock_timeout = '5s';
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = current_schema()
          AND table_name = 'task_assignees'
          AND column_name = 'assigned_at'
    ) THEN
        ALTER TABLE task_assignees
            ALTER COLUMN assigned_at SET DEFAULT CURRENT_TIMESTAMP;
    END IF;
END $$;
COMMIT;
