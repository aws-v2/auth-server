package org.serwin.auth_server.dto.org.admin.members;


import jakarta.validation.constraints.*;

public record AcceptInvitationRequest(
        @NotBlank String token,
        @NotBlank @Size(max = 100) String fullName,
        @NotBlank @Size(min = 12, max = 72) String password) {}