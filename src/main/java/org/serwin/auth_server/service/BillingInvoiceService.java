package org.serwin.auth_server.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.serwin.auth_server.dto.billing_dto.GeneratedInvoice;
import org.serwin.auth_server.entities.BillingInvoice;
import org.serwin.auth_server.entities.User;
import org.serwin.auth_server.enums.Role;
import org.serwin.auth_server.exception.BillingException;
import org.serwin.auth_server.messaging.NatsService;
import org.serwin.auth_server.repository.BillingInvoiceRepository;
import org.serwin.auth_server.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class BillingInvoiceService {

    private final NatsService natsService;
    private final ObjectMapper objectMapper;
    private final EmailService emailService;
    private final BillingInvoiceRepository invoiceRepository;
    private final UserRepository userRepository;

    @Value("${nats.prefix}")
    private String natsPrefix;

    public void processDueUsers() {
        List<User> dueUsers = userRepository.findByNextBillingAtLessThanEqualAndRoleNot(
                LocalDateTime.now(), Role.SYSTEM);
        for (User user : dueUsers) {
            try {
                if (processUser(user)) {
                    user.setNextBillingAt(user.getBillingCycle().nextAfter(
                            user.getNextBillingAt(), user.getCreatedAt()));
                    user.setLastInvoiceRequestedAt(Instant.now());
                    userRepository.save(user);
                }
            } catch (Exception e) {
                log.error("Failed billing run for user {}", user.getId(), e);
            }
        }
    }

    private boolean processUser(User user) throws JsonProcessingException {
        String subject = natsPrefix + ".auth.billing.create_invoice";
        JsonNode response = natsService.request(subject, Map.of(
                "user_id", user.getId().toString(),
                "billing_cycle", user.getBillingCycle().name().toLowerCase()), JsonNode.class);
        if (response == null || response.isNull()) {
            throw new IllegalStateException("Billing service returned no invoice response");
        }

        List<GeneratedInvoice> invoices = parseInvoices(response);
        boolean allProcessed = true;
        for (GeneratedInvoice generatedInvoice : invoices) {
            try {
                if (!processInvoice(user, generatedInvoice)) {
                    allProcessed = false;
                }
            } catch (JsonProcessingException e) {
                log.error("Failed to process invoice for user {}", user.getId(), e);
                allProcessed = false;
            }
        }
        return allProcessed;
    }

    @Transactional(noRollbackFor = BillingException.class)
    public List<GeneratedInvoice> requestInvoice(String email) {
        User user = userRepository.findByEmailForUpdate(email)
                .orElseThrow(() -> new BillingException("User not found", HttpStatus.NOT_FOUND));

        if (user.getCreatedAt() == null) {
            throw new BillingException("Could not determine the start of the billing period",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
        Instant periodStart = user.getLastInvoiceRequestedAt() != null
                ? user.getLastInvoiceRequestedAt()
                : user.getCreatedAt().toInstant(ZoneOffset.UTC);
        Instant periodEnd = Instant.now();
        if (!periodStart.isBefore(periodEnd)) {
            throw new BillingException("There is no new billing activity to invoice", HttpStatus.CONFLICT);
        }

        String subject = natsPrefix + ".auth.billing.create_invoice";
        JsonNode response = natsService.request(subject, Map.of(
                "user_id", user.getId().toString(),
                "billing_cycle", user.getBillingCycle().name().toLowerCase(),
                "period_start", periodStart.toString(),
                "period_end", periodEnd.toString()), JsonNode.class);
        if (response == null || response.isNull()) {
            throw new BillingException("Could not create invoice", HttpStatus.BAD_GATEWAY);
        }

        List<GeneratedInvoice> invoices;
        try {
            invoices = parseInvoices(response);
        } catch (JsonProcessingException e) {
            log.error("Could not parse invoices returned for user {}", user.getId(), e);
            throw new BillingException("Could not process generated invoice", HttpStatus.BAD_GATEWAY);
        }

        if (invoices.isEmpty()) {
            throw new BillingException("Billing service returned no invoice", HttpStatus.BAD_GATEWAY);
        }
        user.setLastInvoiceRequestedAt(periodEnd);
        userRepository.save(user);

        for (GeneratedInvoice generatedInvoice : invoices) {
            try {
                if (!processInvoice(user, generatedInvoice)) {
                    throw new BillingException("Could not deliver generated invoice", HttpStatus.BAD_GATEWAY);
                }
            } catch (JsonProcessingException e) {
                log.error("Failed to process on-demand invoice for user {}", user.getId(), e);
                throw new BillingException("Could not process generated invoice", HttpStatus.BAD_GATEWAY);
            }
        }

        return invoices;
    }

    private List<GeneratedInvoice> parseInvoices(JsonNode response) throws JsonProcessingException {
        List<GeneratedInvoice> invoices = new ArrayList<>();
        if (response.isArray()) {
            for (JsonNode node : response) {
                invoices.add(objectMapper.treeToValue(node, GeneratedInvoice.class));
            }
        } else {
            invoices.add(objectMapper.treeToValue(response, GeneratedInvoice.class));
        }
        return invoices;
    }

    private boolean processInvoice(User user, GeneratedInvoice generatedInvoice) throws JsonProcessingException {
        if (generatedInvoice == null || generatedInvoice.invoice() == null) {
            log.error("Billing service returned an invoice without its document for user {}", user.getId());
            return false;
        }
        GeneratedInvoice.InvoiceDocument invoice = generatedInvoice.invoice();
        if (invoice.id() == null || invoice.id().isBlank()
                || invoice.periodStart() == null || invoice.periodEnd() == null
                || generatedInvoice.htmlTemplate() == null || generatedInvoice.htmlTemplate().isBlank()) {
            log.error("Billing service returned an incomplete invoice for user {}", user.getId());
            return false;
        }

        BillingInvoice savedInvoice = invoiceRepository.findByInvoiceId(invoice.id()).orElse(null);
        if (savedInvoice != null) {
            if (!savedInvoice.getUser().getId().equals(user.getId())) {
                log.error("Invoice {} is already associated with a different user", invoice.id());
                return false;
            }
            if (savedInvoice.getDeliveryStatus() == BillingInvoice.DeliveryStatus.PAID) {
                return true;
            }
            if (savedInvoice.getDeliveryStatus() == BillingInvoice.DeliveryStatus.PENDING_PAYMENT) {
                return publishReceipt(user, invoice.id(), true);
            }
        }

        boolean delivered;
        try {
            emailService.sendMailjetEmail(
                    user.getEmail(),
                    "Invoice " + (invoice.number() == null ? invoice.id() : invoice.number()),
                    generatedInvoice.htmlTemplate());
            delivered = true;
        } catch (Exception e) {
            log.error("Failed to email invoice {} to user {}", invoice.id(), user.getId(), e);
            delivered = false;
        }

        if (savedInvoice == null) {
            savedInvoice = new BillingInvoice();
            savedInvoice.setInvoiceId(invoice.id());
            savedInvoice.setUser(user);
        }
        savedInvoice.setInvoiceNumber(invoice.number());
        savedInvoice.setTenantId(invoice.tenantId());
        savedInvoice.setPeriodStart(invoice.periodStart());
        savedInvoice.setPeriodEnd(invoice.periodEnd());
        savedInvoice.setInvoiceData(objectMapper.writeValueAsString(invoice));
        savedInvoice.setDeliveryStatus(delivered
                ? BillingInvoice.DeliveryStatus.PENDING_PAYMENT
                : BillingInvoice.DeliveryStatus.DELIVERY_FAILED);
        savedInvoice.setUpdatedAt(Instant.now());
        invoiceRepository.save(savedInvoice);

        return publishReceipt(user, invoice.id(), delivered) && delivered;
    }

    private boolean publishReceipt(User user, String invoiceId, boolean delivered) {
        String subject = natsPrefix + ".auth.billing.invoice_reciept";
        return natsService.publish(subject, Map.of(
                "user_id", user.getId().toString(),
                "invoice_id", invoiceId,
                "status", delivered ? "success" : "failed"));
    }

    @Transactional
    public void markInvoicePaid(String invoiceId) {
        BillingInvoice invoice = invoiceRepository.findByInvoiceId(invoiceId).orElse(null);
        if (invoice == null) {
            log.warn("Received paid event for unknown invoice {}", invoiceId);
            return;
        }
        invoice.setDeliveryStatus(BillingInvoice.DeliveryStatus.PAID);
        invoice.setUpdatedAt(Instant.now());
        invoiceRepository.save(invoice);
    }
}
