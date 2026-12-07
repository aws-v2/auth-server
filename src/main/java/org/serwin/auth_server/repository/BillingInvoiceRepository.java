package org.serwin.auth_server.repository;

import org.serwin.auth_server.entities.BillingInvoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface BillingInvoiceRepository extends JpaRepository<BillingInvoice, UUID> {
    Optional<BillingInvoice> findByInvoiceId(String invoiceId);
}
