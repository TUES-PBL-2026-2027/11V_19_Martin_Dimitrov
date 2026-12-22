CREATE TABLE delivery_attempts (
    id              uuid PRIMARY KEY,
    notification_id uuid        NOT NULL REFERENCES notifications (id),
    attempt_number  integer     NOT NULL,
    outcome         varchar(30) NOT NULL,
    error_message   text,
    attempted_at    timestamptz NOT NULL,
    UNIQUE (notification_id, attempt_number)
);
