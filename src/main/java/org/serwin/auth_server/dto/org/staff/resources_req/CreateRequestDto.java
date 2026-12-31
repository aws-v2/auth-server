package org.serwin.auth_server.dto.org.staff.resources_req;

import org.serwin.auth_server.entities.org.resources_req.RequestType;

import jakarta.validation.constraints.*;

public record CreateRequestDto(
        @NotBlank @Size(max = 100) String title,
        @NotNull RequestType type,
        @NotBlank @Size(max = 1000) String description,
        @NotBlank @Size(max = 150) String requestedCapacity,
        @NotBlank @Size(max = 2000) String justification) {}
