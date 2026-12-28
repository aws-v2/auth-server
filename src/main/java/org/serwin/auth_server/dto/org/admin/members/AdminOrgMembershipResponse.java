package org.serwin.auth_server.dto.org.admin.members;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.serwin.auth_server.enums.MembershipRole;

import java.util.Locale;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AdminOrgMembershipResponse(
        UUID id,
        String name,
        String slug,
        String domain,
        String role
) {
    public AdminOrgMembershipResponse(UUID id, String name, String slug, String domain, MembershipRole role) {
        this(id, name, slug, domain, role == null ? null : role.name().toLowerCase(Locale.ROOT));
    }
}
