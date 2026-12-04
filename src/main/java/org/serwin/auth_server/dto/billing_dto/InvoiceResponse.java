package org.serwin.auth_server.dto.billing_dto;


import com.stripe.model.Invoice;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Currency;
import java.util.Locale;

public record InvoiceResponse(
        String id,
        String number,
        LocalDate date,
        long amountMinor,
        String amount,       // formatted, e.g. "USD 12.50"
        String currency,
        String status,       // paid, open, draft, void, uncollectible
        String pdfUrl,
        String hostedUrl
) {

    public static InvoiceResponse from(Invoice inv) {
        String cur = inv.getCurrency() != null ? inv.getCurrency().toUpperCase() : "USD";

        // Paid invoices show what was paid, others show what is still due
        long minor = "paid".equals(inv.getStatus())
                ? nz(inv.getAmountPaid())
                : nz(inv.getAmountDue());

        return new InvoiceResponse(
                inv.getId(),
                inv.getNumber(),
                inv.getCreated() != null
                        ? Instant.ofEpochSecond(inv.getCreated()).atZone(ZoneOffset.UTC).toLocalDate()
                        : null,
                minor,
                format(minor, cur),
                cur,
                inv.getStatus(),
                inv.getInvoicePdf(),
                inv.getHostedInvoiceUrl()
        );
    }

    private static long nz(Long v) {
        return v == null ? 0L : v;
    }

    private static String format(long minor, String currencyCode) {
        int digits;
        try {
            digits = Currency.getInstance(currencyCode).getDefaultFractionDigits();
        } catch (IllegalArgumentException e) {
            digits = 2;
        }
        BigDecimal value = BigDecimal.valueOf(minor, Math.max(digits, 0));
        return String.format(Locale.US, "%s %,.2f", currencyCode, value);
    }
}