package org.serwin.auth_server.dto.org.admin;


import java.util.Set;

import org.serwin.auth_server.enums.org.admin.Permission;

import jakarta.validation.constraints.NotNull;

public record UpdatePermissionsRequest(@NotNull Set<@NotNull Permission> permissions) {
}