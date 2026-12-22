CREATE TABLE channel_configs (
    id                 uuid PRIMARY KEY,
    business_id        uuid        NOT NULL REFERENCES business (id),
    channel            varchar(20) NOT NULL,
    enabled            boolean     NOT NULL,
    settings_encrypted bytea,
    created_at         timestamptz NOT NULL,
    UNIQUE (business_id, channel)
);
