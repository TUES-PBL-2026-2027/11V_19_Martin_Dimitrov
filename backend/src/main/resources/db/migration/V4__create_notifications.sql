CREATE TABLE notification_requests (
    id              uuid PRIMARY KEY,
    business_id     uuid         NOT NULL REFERENCES business (id),
    idempotency_key varchar(255) NOT NULL,
    request_hash    varchar(64)  NOT NULL,
    created_at      timestamptz  NOT NULL,
    UNIQUE (business_id, idempotency_key)
);

CREATE TABLE notifications (
    id               uuid PRIMARY KEY,
    request_id       uuid        NOT NULL REFERENCES notification_requests (id),
    template_id      uuid REFERENCES templates (id) ON DELETE SET NULL,
    channel          varchar(20) NOT NULL,
    recipient        varchar(255),
    rendered_subject text,
    rendered_body    text        NOT NULL,
    status           varchar(20) NOT NULL,
    created_at       timestamptz NOT NULL,
    updated_at       timestamptz NOT NULL,
    UNIQUE (request_id, channel)
);

CREATE TABLE inbox_messages (
    id              uuid PRIMARY KEY,
    notification_id uuid         NOT NULL UNIQUE REFERENCES notifications (id),
    recipient       varchar(255) NOT NULL,
    read_at         timestamptz,
    created_at      timestamptz  NOT NULL
);

CREATE INDEX inbox_messages_by_recipient ON inbox_messages (recipient, created_at DESC);
