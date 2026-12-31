package org.serwin.auth_server.controller;




import com.stripe.exception.StripeException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.serwin.auth_server.dto.billing_dto.*;
import org.serwin.auth_server.service.BillingInvoiceService;
import org.serwin.auth_server.service.BillingService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/auth/billing")
@RequiredArgsConstructor
@Slf4j
public class PaymentController {

    private final BillingService billingService;
    private final BillingInvoiceService billingInvoiceService;

    /** Step 1 of card save: returns a SetupIntent client secret for Stripe.js. */
    @PostMapping("/card/setup-intent")
    public ResponseEntity<SetupIntentResponse> createSetupIntent(Authentication auth)
            throws StripeException {
        String clientSecret = billingService.createSetupIntent(auth.getName());
        return ResponseEntity.ok(new SetupIntentResponse(clientSecret));
    }

    /** Step 2: the frontend calls this after stripe.confirmCardSetup succeeds. */
    @PostMapping("/card/confirm")
    public ResponseEntity<Void> confirmCard(Authentication auth,
                                            @Valid @RequestBody ConfirmCardRequest request)
            throws StripeException {
        billingService.confirmCard(auth.getName(), request.setupIntentId());
        return ResponseEntity.noContent().build();
    }

    /** Lists the user's saved cards (brand, last4, expiry only). */
    @GetMapping("/payment-methods")
    public ResponseEntity<List<PaymentMethodResponse>> listPaymentMethods(Authentication auth) {
        return ResponseEntity.ok(billingService.list(auth.getName()));
    }

    @GetMapping("/invoices")
    public ResponseEntity<List<InvoiceResponse>> listInvoices(Authentication auth) {
        return ResponseEntity.ok(billingService.listInvoices(auth.getName()));
    }

    @PostMapping("/invoices")
    public ResponseEntity<List<GeneratedInvoice>> requestInvoice(Authentication auth) {
        return ResponseEntity.ok(billingInvoiceService.requestInvoice(auth.getName()));
    }

    @GetMapping ("/invoices/{invoiceId}")
    public ResponseEntity<InvoiceResponse> getInvoice(Authentication auth, @PathVariable String invoiceId) {
        return ResponseEntity.ok(billingService.getInvoice(auth.getName(), invoiceId));
    }
}