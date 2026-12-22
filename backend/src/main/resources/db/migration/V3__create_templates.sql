CREATE TABLE templates (
    id          uuid PRIMARY KEY,
    business_id uuid         NOT NULL REFERENCES business (id),
    name        varchar(100) NOT NULL,
    is_default  boolean      NOT NULL,
    created_at  timestamptz  NOT NULL,
    UNIQUE (business_id, name)
);

CREATE UNIQUE INDEX one_default_template_per_business ON templates (business_id) WHERE is_default;

CREATE TABLE template_contents (
    id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    template_id uuid        NOT NULL REFERENCES templates (id) ON DELETE CASCADE,
    channel     varchar(20) NOT NULL,
    subject     varchar(200),
    body        text        NOT NULL,
    UNIQUE (template_id, channel)
);
