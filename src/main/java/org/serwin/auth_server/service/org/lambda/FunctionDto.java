package org.serwin.auth_server.service.org.lambda;

import java.time.Instant;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

 

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FunctionDto {
    private UUID id;
    private UUID organizationId;
    private String name;
    private String status;
    private String runtime;
    private String version;
    private String handler;
    private Integer memoryMb;
    private Integer timeoutSeconds;
    private Long invocations30d;
    private Instant lastInvokedAt;
    private boolean createdByMe;
    private boolean assignedToMe;
    private Instant createdAt;
    private Instant updatedAt;
}
