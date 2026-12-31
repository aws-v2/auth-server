package org.serwin.auth_server.scheduled;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.serwin.auth_server.service.BillingInvoiceService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class BillingInvoiceJob {

    private final BillingInvoiceService billingInvoiceService;

    @Scheduled(fixedDelayString = "${scheduled.billing-invoice.fixed-delay-ms:60000}")
    public void processDueInvoices() {
        log.debug("Checking for due billing invoices");
        billingInvoiceService.processDueUsers();
    }
}
