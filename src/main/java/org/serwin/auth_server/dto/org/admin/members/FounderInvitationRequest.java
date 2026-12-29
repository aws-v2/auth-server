package org.serwin.auth_server.dto.org.admin.members;

import jakarta.validation.constraints.*;

public record FounderInvitationRequest(@NotBlank @Email @Size(max = 255) String email) {}