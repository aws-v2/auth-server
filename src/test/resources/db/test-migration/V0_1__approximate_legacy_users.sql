-- TEST ONLY: approximate pre-V1 users schema derived from User.java and V1/V2.
-- Confirm this baseline against a real dev pg_dump --schema-only before relying on
-- it as an exact representation of a deployed database.
CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    mfa_enabled BOOLEAN,
    mfa_secret VARCHAR(255),
    email_verified BOOLEAN,
    role VARCHAR(255),
    verification_token VARCHAR(255),
    enabled BOOLEAN,
    created_at TIMESTAMP WITHOUT TIME ZONE,
    stripe_customer_id VARCHAR(64) UNIQUE,
    billing_verified BOOLEAN NOT NULL
);
