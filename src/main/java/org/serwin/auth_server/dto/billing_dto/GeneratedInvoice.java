package org.serwin.auth_server.dto.billing_dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GeneratedInvoice(
        @JsonProperty("invoice") InvoiceDocument invoice,
        @JsonProperty("html_template") String htmlTemplate) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record InvoiceDocument(
            String id,
            String number,
            @JsonProperty("tenant_id") String tenantId,
            @JsonProperty("period_start") Instant periodStart,
            @JsonProperty("period_end") Instant periodEnd,
            @JsonProperty("issue_date") Instant issueDate,
            @JsonProperty("due_date") Instant dueDate,
            String currency,
            String status,
            @JsonProperty("subtotal_minor") long subtotalMinor,
            @JsonProperty("tax_minor") long taxMinor,
            @JsonProperty("total_due_minor") long totalDueMinor,
            List<JsonNode> items) {
    }
}
