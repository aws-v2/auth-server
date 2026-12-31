ALTER TABLE users
    ADD COLUMN IF NOT EXISTS billing_cycle VARCHAR(16) NOT NULL DEFAULT 'WEEKLY',
    ADD COLUMN IF NOT EXISTS next_billing_at TIMESTAMP;

UPDATE users
SET next_billing_at = COALESCE(created_at, NOW()) + INTERVAL '7 days'
WHERE next_billing_at IS NULL;

ALTER TABLE users
    ALTER COLUMN next_billing_at SET NOT NULL;

CREATE TABLE IF NOT EXISTS billing_invoices (
    id UUID PRIMARY KEY,
    invoice_id VARCHAR(128) NOT NULL,
    invoice_number VARCHAR(128),
    tenant_id VARCHAR(128),
    period_start TIMESTAMPTZ NOT NULL,
    period_end TIMESTAMPTZ NOT NULL,
    invoice_data TEXT NOT NULL,
    delivery_status VARCHAR(32) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    user_id UUID NOT NULL REFERENCES users (id),
    CONSTRAINT uk_billing_invoices_invoice_id UNIQUE (invoice_id)
);
