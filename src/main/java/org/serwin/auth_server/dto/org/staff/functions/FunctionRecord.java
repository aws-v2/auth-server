package org.serwin.auth_server.dto.org.staff.functions;

import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FunctionRecord {
    private UUID id;
    private UUID organizationId;
    private String name;
    private String status;
    private String runtime;
    private String version;
    private String handler;
    private Integer memoryMb;
    private Integer timeoutSeconds;
    private UUID createdBy;
    private boolean assignedToCurrentUser;
    private Instant createdAt;
    private Instant updatedAt;
}
 