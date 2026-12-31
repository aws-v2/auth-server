package org.serwin.auth_server.dto.org.admin;


import java.util.List;
import java.util.UUID;

import org.serwin.auth_server.enums.MembershipStatus;
import org.serwin.auth_server.enums.org.admin.Permission;


public record MemberResponse(
        UUID id,
        String name,
        String email,
        String type,          // "founder" or "associate"
        MembershipStatus status,  // "active" or "suspended" in JSON
        List<Permission> permissions) {
}