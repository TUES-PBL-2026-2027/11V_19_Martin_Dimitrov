CREATE TABLE delivery_jobs (
    id              uuid PRIMARY KEY,
    notification_id uuid        NOT NULL UNIQUE REFERENCES notifications (id),
    attempt_count   integer     NOT NULL,
    next_attempt_at timestamptz NOT NULL,
    lease_token     uuid,
    lease_until     timestamptz,
    completed_at    timestamptz
);

CREATE INDEX delivery_jobs_due ON delivery_jobs (next_attempt_at) WHERE completed_at IS NULL AND lease_token IS NULL;
CREATE INDEX delivery_jobs_leased ON delivery_jobs (lease_until) WHERE lease_token IS NOT NULL;
