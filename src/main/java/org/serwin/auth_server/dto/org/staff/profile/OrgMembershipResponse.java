package org.serwin.auth_server.dto.org.staff.profile;

import com.fasterxml.jackson.annotation.JsonInclude;

import org.serwin.auth_server.entities.Account;
import org.serwin.auth_server.entities.org.Organization;
import org.serwin.auth_server.enums.MembershipRole;

import java.util.Locale;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record OrgMembershipResponse(
        UUID id,
        String name,
        String slug,
        String domain,
        String role
) {
    public OrgMembershipResponse(UUID id, String name, String slug, String domain, MembershipRole role) {
        this(id, name, slug, domain, role == null ? null : role.name().toLowerCase(Locale.ROOT));
    }

    public static OrgMembershipResponse from(Organization org, Account account, String role) {
    return new OrgMembershipResponse(
            org.getId(),
            org.getName(),
            org.getSlug(),
            org.getDomain(),
            role
    );
}
}
