package org.serwin.auth_server.service;

import com.stripe.exception.InvalidRequestException;
import com.stripe.exception.StripeException;
import com.stripe.model.Customer;
import com.stripe.model.PaymentMethod;
import com.stripe.model.SetupIntent;
import com.stripe.net.RequestOptions;
import com.stripe.param.CustomerCreateParams;
import com.stripe.param.CustomerUpdateParams;
import com.stripe.param.SetupIntentCreateParams;
import com.stripe.param.SetupIntentRetrieveParams;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.serwin.auth_server.dto.billing_dto.InvoiceResponse;
import org.serwin.auth_server.dto.billing_dto.PaymentMethodResponse;
import org.serwin.auth_server.entities.SavedPaymentMethod;
import org.serwin.auth_server.entities.User;
import org.serwin.auth_server.messaging.NatsService;
// import org.serwin.auth_server.dto.billing.PaymentMethodResponse;
// import org.serwin.auth_server.entity.SavedPaymentMethod;
// import org.serwin.auth_server.entity.User;
import org.serwin.auth_server.exception.BillingException;
import org.serwin.auth_server.repository.SavedPaymentMethodRepository;
import org.serwin.auth_server.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class BillingService {

    private final UserRepository userRepository;
    private final SavedPaymentMethodRepository paymentMethodRepository;
    private final NatsService natsService;

    @Value("${nats.prefix}")
    private String natsPrefix;

    /**
     * Step 1: create (or reuse) the Stripe customer, then create a SetupIntent
     * and return its client secret for Stripe.js.
     */
    @Transactional
    public String createSetupIntent(String email) throws StripeException {
        User user = userRepository.findByEmailForUpdate(email)
                .orElseThrow(() -> new BillingException("User not found", HttpStatus.NOT_FOUND));

        if (user.getStripeCustomerId() == null) {
            Customer customer = Customer.create(
                    CustomerCreateParams.builder()
                            .setEmail(user.getEmail())
                            .putMetadata("user_id", String.valueOf(user.getId()))
                            .build(),
                    RequestOptions.builder()
                            .setIdempotencyKey("customer-create-user-" + user.getId())
                            .build());
            user.setStripeCustomerId(customer.getId());
            userRepository.save(user);
        }

        SetupIntent setupIntent = SetupIntent.create(
                SetupIntentCreateParams.builder()
                        .setCustomer(user.getStripeCustomerId())
                        .addPaymentMethodType("card")
                        .setUsage(SetupIntentCreateParams.Usage.OFF_SESSION) // charge later without the user present
                        .build());

        return setupIntent.getClientSecret();
    }

    /**
     * Step 2 (called by the frontend): verify the SetupIntent directly with Stripe
     * and save the card. Never trust anything the client says about its status.
     */
    @Transactional
    public void confirmCard(String email, String setupIntentId) throws StripeException {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BillingException("User not found", HttpStatus.NOT_FOUND));

        SetupIntent setupIntent = retrieveWithPaymentMethod(setupIntentId);

        if (user.getStripeCustomerId() == null
                || !user.getStripeCustomerId().equals(setupIntent.getCustomer())) {
            throw new BillingException("Setup intent does not belong to this account", HttpStatus.FORBIDDEN);
        }

        finalizeSetupIntent(user, setupIntent);
    }

    /**
     * Called by the webhook. Same result as confirmCard, but the user is found
     * through the Stripe customer ID, because there is no logged-in user here.
     */
    @Transactional
    public void handleSetupIntentSucceeded(String setupIntentId) throws StripeException {
        SetupIntent setupIntent = retrieveWithPaymentMethod(setupIntentId);
        if (setupIntent.getCustomer() == null) {
            return;
        }

        Optional<User> user = userRepository.findByStripeCustomerId(setupIntent.getCustomer());
        if (user.isEmpty()) {
            log.warn("Webhook received for unknown Stripe customer {}", setupIntent.getCustomer());
            return;
        }
        finalizeSetupIntent(user.get(), setupIntent);
    }

    @Transactional(readOnly = true)
    public List<PaymentMethodResponse> list(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BillingException("User not found", HttpStatus.NOT_FOUND));

        return paymentMethodRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(p -> new PaymentMethodResponse(
                        p.getId(), p.getBrand(), p.getLast4(),
                        p.getExpMonth(), p.getExpYear(), p.isDefaultMethod()))
                .toList();
    }

    // ───────────────────────── internals ─────────────────────────

    private SetupIntent retrieveWithPaymentMethod(String setupIntentId) throws StripeException {
        try {
            return SetupIntent.retrieve(
                    setupIntentId,
                    SetupIntentRetrieveParams.builder().addExpand("payment_method").build(),
                    RequestOptions.getDefault());
        } catch (InvalidRequestException e) {
            throw new BillingException("Invalid setup intent", HttpStatus.BAD_REQUEST);
        }
    }

    /**
     * Idempotent: safe if both the frontend confirm call and the webhook arrive,
     * in either order, or if the frontend retries.
     */
    private void finalizeSetupIntent(User user, SetupIntent setupIntent) throws StripeException {
        if (!"succeeded".equals(setupIntent.getStatus())) {
            throw new BillingException("Card not verified", HttpStatus.BAD_REQUEST);
        }

        PaymentMethod pm = setupIntent.getPaymentMethodObject();
        if (pm == null || pm.getCard() == null) {
            throw new BillingException("No card attached to setup intent", HttpStatus.BAD_REQUEST);
        }

        // Already saved (webhook beat the frontend, or a retry)
        if (paymentMethodRepository.findByStripePmId(pm.getId()).isPresent()) {
            markVerified(user);
            return;
        }

        // Make it the default card on the Stripe customer
        Customer.retrieve(user.getStripeCustomerId()).update(
                CustomerUpdateParams.builder()
                        .setInvoiceSettings(
                                CustomerUpdateParams.InvoiceSettings.builder()
                                        .setDefaultPaymentMethod(pm.getId())
                                        .build())
                        .build());

        paymentMethodRepository.clearDefaults(user.getId());

        SavedPaymentMethod saved = new SavedPaymentMethod();
        saved.setUser(user);
        saved.setStripePmId(pm.getId());
        saved.setBrand(pm.getCard().getBrand());
        saved.setLast4(pm.getCard().getLast4());
        saved.setExpMonth(pm.getCard().getExpMonth().intValue());
        saved.setExpYear(pm.getCard().getExpYear().intValue());
        saved.setDefaultMethod(true);
        paymentMethodRepository.save(saved);

        markVerified(user);
    }

    private void markVerified(User user) {
        if (!user.isBillingVerified()) {
            user.setBillingVerified(true);
            userRepository.save(user);
        }
    }
    @Transactional(readOnly = true)
    public List<InvoiceResponse> listInvoices(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        String subject = String.format("%s.auth.billing.all_invoices", natsPrefix);
        InvoiceResponse[] invoices = natsService.request(
                subject,
                Map.of("user_id", user.getId().toString()),
                InvoiceResponse[].class);

        if (invoices == null) {
            throw new BillingException("Could not load invoices", HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return List.of(invoices);
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoice(String email, String invoiceId) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        String subject = String.format("%s.auth.billing.invoice", natsPrefix);
        InvoiceResponse invoice = natsService.request(
                subject,
                Map.of("invoice_id", invoiceId, "user_id", user.getId().toString()),
                InvoiceResponse.class);

        if (invoice == null) {
            throw new BillingException("Could not load invoice", HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return invoice;
    }
}