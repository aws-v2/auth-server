package org.serwin.auth_server.dto.billing_dto;

import java.util.UUID;

public record PaymentMethodResponse(
    UUID id, 
    String brand, 
    String last4,                                
    int expMonth, 
    int expYear, 
    boolean defaultMethod) {}