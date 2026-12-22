CREATE TABLE business (
    id              uuid PRIMARY KEY,
    login_email     varchar(254) NOT NULL UNIQUE,
    password_hash   varchar(100) NOT NULL,
    company_name    varchar(200) NOT NULL,
    message_prefix  varchar(200) NOT NULL,
    message_suffix  varchar(200) NOT NULL,
    api_key_prefix  varchar(20)  NOT NULL,
    api_key_hash    varchar(64)  NOT NULL UNIQUE,
    allowed_origins text[]       NOT NULL DEFAULT '{}',
    created_at      timestamptz  NOT NULL
);
