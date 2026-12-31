package org.serwin.auth_server.dto.org.admin;

import org.serwin.auth_server.enums.MemberStatus;

import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(@NotNull MemberStatus status) {
}