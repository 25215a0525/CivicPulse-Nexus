-- Additive, rerunnable Milestone 4 event persistence migration.
-- Existing certificate rows are preserved; their fee remains NULL because no
-- certificate fee was recorded before this migration.

ALTER TABLE certificates
    ADD COLUMN IF NOT EXISTS certificate_fee NUMERIC(19,2);

CREATE TABLE IF NOT EXISTS domain_event_outbox (
    id BIGSERIAL PRIMARY KEY,
    event_key VARCHAR(160) NOT NULL UNIQUE,
    topic VARCHAR(120) NOT NULL,
    message_key VARCHAR(160) NOT NULL,
    payload VARCHAR(4000) NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    last_error VARCHAR(1000),
    next_attempt_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_domain_event_outbox_pending
    ON domain_event_outbox(published_at, next_attempt_at);
