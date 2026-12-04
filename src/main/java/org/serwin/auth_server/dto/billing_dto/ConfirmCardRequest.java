package org.serwin.auth_server.dto.billing_dto;


public record ConfirmCardRequest(@jakarta.validation.constraints.NotBlank String setupIntentId) {}