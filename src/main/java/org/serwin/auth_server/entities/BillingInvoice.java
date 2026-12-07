package org.serwin.auth_server.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "billing_invoices", uniqueConstraints = {
        @UniqueConstraint(name = "uk_billing_invoices_invoice_id", columnNames = "invoice_id")
})
@Getter
@Setter
@NoArgsConstructor
public class BillingInvoice {

    public enum DeliveryStatus {
        DELIVERY_FAILED,
        PENDING_PAYMENT,
        PAID
    }

    @Id
    private UUID id = UUID.randomUUID();

    @Column(name = "invoice_id", nullable = false, length = 128)
    private String invoiceId;

    @Column(name = "invoice_number", length = 128)
    private String invoiceNumber;

    @Column(name = "tenant_id", length = 128)
    private String tenantId;

    @Column(name = "period_start", nullable = false)
    private Instant periodStart;

    @Column(name = "period_end", nullable = false)
    private Instant periodEnd;

    @Column(name = "invoice_data", nullable = false, columnDefinition = "TEXT")
    private String invoiceData;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_status", nullable = false, length = 32)
    private DeliveryStatus deliveryStatus;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
}
