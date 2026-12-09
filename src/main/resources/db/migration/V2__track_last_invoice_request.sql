ALTER TABLE users
    ADD COLUMN IF NOT EXISTS last_invoice_requested_at TIMESTAMPTZ;

UPDATE users
SET last_invoice_requested_at = (
    SELECT MAX(billing_invoices.period_end)
    FROM billing_invoices
    WHERE billing_invoices.user_id = users.id
)
WHERE last_invoice_requested_at IS NULL
  AND EXISTS (
      SELECT 1
      FROM billing_invoices
      WHERE billing_invoices.user_id = users.id
  );
