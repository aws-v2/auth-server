package org.serwin.auth_server.dto.org.staff.profile;


import org.serwin.auth_server.entities.Account;
import org.serwin.auth_server.entities.org.Organization;
import org.serwin.auth_server.enums.AccountStatus;
import org.serwin.auth_server.enums.CompanySize;

import java.time.Instant;
import java.util.UUID;

public record StaffOrgResponse(
        UUID id,
        UUID accountId,
        String name,
        String slug,
        String description,
        CompanySize size,
        String domain,
        AccountStatus status,
        String role,                // the caller's role in this org, matches the frontend OrgMembership
        Instant createdAt
) {
    public static StaffOrgResponse from(Organization o, Account account, String role) {
        return new StaffOrgResponse(
                o.getId(),
                o.getAccountId(),
                o.getName(),
                o.getSlug(),
                o.getDescription(),
                o.getCompanySize(),
                o.getDomain(),
                account.getStatus(),
                role,
                o.getCreatedAt());
    }
}