# Billing invoices

## Request an invoice for current usage

`POST /api/v1/auth/billing/invoices`

Requires the user's normal authentication. The request has no body. It asks the
billing service to invoice the period since the user's previous successful
invoice request (or account creation, on the first request) through the current
time. The generated invoice is saved and delivered through the existing invoice
processing flow, and is also returned to the caller. Existing accounts use the
latest stored invoice period end as their initial boundary.

The response is an array of generated invoice objects:

```json
[
  {
    "invoice": {
      "id": "invoice-id",
      "number": "invoice-number",
      "period_start": "2026-05-06T12:00:00Z",
      "period_end": "2026-05-07T12:00:00Z",
      "total_due_minor": 3000
    },
    "html_template": "<html>...</html>"
  }
]
```

An empty result or an unavailable/invalid billing-service response is returned
as an error. Repeated requests start at the latest invoice request that returned
an invoice, even if local email delivery subsequently fails.
