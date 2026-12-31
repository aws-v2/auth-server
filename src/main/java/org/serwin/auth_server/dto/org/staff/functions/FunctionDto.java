package org.serwin.auth_server.dto.org.staff.functions;

import java.time.Instant;
import java.util.UUID;

public record FunctionDto(
        UUID id,
        UUID organizationId,
        String name,
        String status,
        String runtime,
        String version,
        String handler,
        Integer memoryMb,
        Integer timeoutSeconds,
        Long invocations30d,
        Instant lastInvokedAt,
        boolean createdByMe,
        boolean assignedToMe,
        Instant createdAt,
        Instant updatedAt
) {}