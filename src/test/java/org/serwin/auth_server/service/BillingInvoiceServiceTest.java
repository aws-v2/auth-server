package org.serwin.auth_server.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.serwin.auth_server.entities.BillingInvoice;
import org.serwin.auth_server.entities.User;
import org.serwin.auth_server.dto.billing_dto.GeneratedInvoice;
import org.serwin.auth_server.enums.BillingCycle;
import org.serwin.auth_server.exception.BillingException;
import org.serwin.auth_server.messaging.NatsService;
import org.serwin.auth_server.repository.BillingInvoiceRepository;
import org.serwin.auth_server.repository.UserRepository;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BillingInvoiceServiceTest {

    @Mock private NatsService natsService;
    @Mock private EmailService emailService;
    @Mock private BillingInvoiceRepository invoiceRepository;
    @Mock private UserRepository userRepository;

    @Spy private ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @InjectMocks
    private BillingInvoiceService billingInvoiceService;

    @Test
    void dueUserWithMultipleInvoicesGetsOneEmailAndReceiptPerInvoice() throws Exception {
        ReflectionTestUtils.setField(billingInvoiceService, "natsPrefix", "test.v1");
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("billing@example.com");
        user.setBillingCycle(BillingCycle.WEEKLY);
        user.setCreatedAt(LocalDateTime.of(2026, 5, 1, 12, 0));
        user.setNextBillingAt(LocalDateTime.of(2026, 5, 8, 12, 0));

        JsonNode response = objectMapper.readTree("""
                [
                  {"invoice":{"id":"inv-1","number":"001","tenant_id":"tenant-1","period_start":"2026-05-01T00:00:00Z","period_end":"2026-05-08T00:00:00Z","issue_date":"2026-05-08T00:00:00Z","currency":"USD","status":"open","subtotal_minor":1000,"tax_minor":0,"total_due_minor":1000,"items":[]},"html_template":"<p>Invoice 1</p>"},
                  {"invoice":{"id":"inv-2","number":"002","tenant_id":"tenant-1","period_start":"2026-05-08T00:00:00Z","period_end":"2026-05-15T00:00:00Z","issue_date":"2026-05-15T00:00:00Z","currency":"USD","status":"open","subtotal_minor":2000,"tax_minor":0,"total_due_minor":2000,"items":[]},"html_template":"<p>Invoice 2</p>"}
                ]
                """);
        when(userRepository.findByNextBillingAtLessThanEqualAndRoleNot(any(), any()))
                .thenReturn(List.of(user));
        when(natsService.request(eq("test.v1.auth.billing.create_invoice"), any(), eq(JsonNode.class)))
                .thenReturn(response);
        when(natsService.publish(anyString(), any())).thenReturn(true);
        when(invoiceRepository.findByInvoiceId(anyString())).thenReturn(Optional.empty());

        billingInvoiceService.processDueUsers();

        verify(emailService).sendMailjetEmail("billing@example.com", "Invoice 001", "<p>Invoice 1</p>");
        verify(emailService).sendMailjetEmail("billing@example.com", "Invoice 002", "<p>Invoice 2</p>");
        ArgumentCaptor<Object> receipts = ArgumentCaptor.forClass(Object.class);
        verify(natsService, times(2)).publish(eq("test.v1.auth.billing.invoice_reciept"), receipts.capture());
        assertThat(receipts.getAllValues()).allSatisfy(payload -> {
            @SuppressWarnings("unchecked")
            Map<String, String> receipt = (Map<String, String>) payload;
            assertThat(receipt.get("status")).isEqualTo("success");
        });
        verify(invoiceRepository, times(2)).save(any(BillingInvoice.class));
        verify(userRepository).save(user);
        assertThat(user.getNextBillingAt()).isEqualTo(LocalDateTime.of(2026, 5, 15, 12, 0));
    }

    @Test
    void onDemandInvoiceCoversTimeSinceLastRequestAndRecordsNewBoundary() throws Exception {
        ReflectionTestUtils.setField(billingInvoiceService, "natsPrefix", "test.v1");
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("billing@example.com");
        user.setBillingCycle(BillingCycle.WEEKLY);
        user.setCreatedAt(LocalDateTime.of(2026, 5, 1, 12, 0));
        Instant previousRequest = Instant.parse("2026-05-06T12:00:00Z");
        user.setLastInvoiceRequestedAt(previousRequest);
        JsonNode generatedResponse = objectMapper.readTree("""
                {"invoice":{"id":"inv-midweek","number":"003","tenant_id":"tenant-1","period_start":"2026-05-06T12:00:00Z","period_end":"2026-05-07T12:00:00Z","issue_date":"2026-05-07T12:00:00Z","currency":"USD","status":"open","subtotal_minor":3000,"tax_minor":0,"total_due_minor":3000,"items":[]},"html_template":"<p>Invoice 3</p>"}
                """);
        when(userRepository.findByEmailForUpdate("billing@example.com")).thenReturn(Optional.of(user));
        when(natsService.request(eq("test.v1.auth.billing.create_invoice"), any(), eq(JsonNode.class)))
                .thenReturn(generatedResponse);
        when(natsService.publish(anyString(), any())).thenReturn(true);
        when(invoiceRepository.findByInvoiceId("inv-midweek")).thenReturn(Optional.empty());

        List<GeneratedInvoice> response = billingInvoiceService.requestInvoice("billing@example.com");

        assertThat(response).hasSize(1);
        assertThat(response.get(0).invoice().id()).isEqualTo("inv-midweek");
        ArgumentCaptor<Object> requestPayload = ArgumentCaptor.forClass(Object.class);
        verify(natsService).request(eq("test.v1.auth.billing.create_invoice"), requestPayload.capture(), eq(JsonNode.class));
        @SuppressWarnings("unchecked")
        Map<String, String> request = (Map<String, String>) requestPayload.getValue();
        assertThat(request.get("period_start")).isEqualTo(previousRequest.toString());
        assertThat(Instant.parse(request.get("period_end"))).isAfter(previousRequest);
        assertThat(user.getLastInvoiceRequestedAt()).isEqualTo(Instant.parse(request.get("period_end")));
        verify(userRepository).save(user);
    }

    @Test
    void firstOnDemandInvoiceStartsAtAccountCreation() throws Exception {
        ReflectionTestUtils.setField(billingInvoiceService, "natsPrefix", "test.v1");
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("billing@example.com");
        user.setBillingCycle(BillingCycle.WEEKLY);
        user.setCreatedAt(LocalDateTime.of(2026, 5, 1, 12, 0));
        JsonNode generatedResponse = objectMapper.readTree("""
                {"invoice":{"id":"inv-first","number":"001","tenant_id":"tenant-1","period_start":"2026-05-01T12:00:00Z","period_end":"2026-05-07T12:00:00Z","issue_date":"2026-05-07T12:00:00Z","currency":"USD","status":"open","subtotal_minor":1000,"tax_minor":0,"total_due_minor":1000,"items":[]},"html_template":"<p>Invoice</p>"}
                """);
        when(userRepository.findByEmailForUpdate("billing@example.com")).thenReturn(Optional.of(user));
        when(natsService.request(eq("test.v1.auth.billing.create_invoice"), any(), eq(JsonNode.class)))
                .thenReturn(generatedResponse);
        when(natsService.publish(anyString(), any())).thenReturn(true);
        when(invoiceRepository.findByInvoiceId("inv-first")).thenReturn(Optional.empty());

        billingInvoiceService.requestInvoice("billing@example.com");

        ArgumentCaptor<Object> requestPayload = ArgumentCaptor.forClass(Object.class);
        verify(natsService).request(eq("test.v1.auth.billing.create_invoice"), requestPayload.capture(), eq(JsonNode.class));
        @SuppressWarnings("unchecked")
        Map<String, String> request = (Map<String, String>) requestPayload.getValue();
        assertThat(Instant.parse(request.get("period_start")))
                .isEqualTo(user.getCreatedAt().toInstant(ZoneOffset.UTC));
    }

    @Test
    void generatedInvoiceAdvancesBoundaryEvenWhenEmailDeliveryFails() throws Exception {
        ReflectionTestUtils.setField(billingInvoiceService, "natsPrefix", "test.v1");
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("billing@example.com");
        user.setBillingCycle(BillingCycle.WEEKLY);
        user.setCreatedAt(LocalDateTime.of(2026, 5, 1, 12, 0));
        JsonNode generatedResponse = objectMapper.readTree("""
                {"invoice":{"id":"inv-undelivered","number":"002","tenant_id":"tenant-1","period_start":"2026-05-01T12:00:00Z","period_end":"2026-05-07T12:00:00Z","issue_date":"2026-05-07T12:00:00Z","currency":"USD","status":"open","subtotal_minor":1000,"tax_minor":0,"total_due_minor":1000,"items":[]},"html_template":"<p>Invoice</p>"}
                """);
        when(userRepository.findByEmailForUpdate("billing@example.com")).thenReturn(Optional.of(user));
        when(natsService.request(eq("test.v1.auth.billing.create_invoice"), any(), eq(JsonNode.class)))
                .thenReturn(generatedResponse);
        when(invoiceRepository.findByInvoiceId("inv-undelivered")).thenReturn(Optional.empty());
        doThrow(new RuntimeException("mail service unavailable"))
                .when(emailService).sendMailjetEmail(anyString(), anyString(), anyString());

        assertThatThrownBy(() -> billingInvoiceService.requestInvoice("billing@example.com"))
                .isInstanceOf(BillingException.class);

        assertThat(user.getLastInvoiceRequestedAt()).isNotNull();
        verify(userRepository).save(user);
        verify(invoiceRepository).save(argThat(invoice ->
                invoice.getDeliveryStatus() == BillingInvoice.DeliveryStatus.DELIVERY_FAILED));
    }
}
