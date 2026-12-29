-- Additive, rerunnable reporting event persistence migration.
-- Existing event and citizen feedback data is preserved.

CREATE TABLE IF NOT EXISTS reporting_events (
    id UUID PRIMARY KEY,
    event_key VARCHAR(240) NOT NULL UNIQUE,
    event_type VARCHAR(80) NOT NULL,
    occurred_at TIMESTAMP NOT NULL,
    department VARCHAR(120),
    amount NUMERIC(19,2),
    within_sla BOOLEAN,
    resolution_hours BIGINT,
    received_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_reporting_events_type_time
    ON reporting_events(event_type, occurred_at);

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = current_schema()
          AND table_name = 'feedback'
          AND column_name = 'citizen_id'
          AND data_type = 'uuid'
    ) THEN
        ALTER TABLE feedback
            ALTER COLUMN citizen_id TYPE VARCHAR(120)
            USING citizen_id::text;
    END IF;
END $$;
