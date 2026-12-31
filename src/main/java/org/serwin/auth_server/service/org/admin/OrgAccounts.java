package org.serwin.auth_server.service.org.admin;

/** Implement with your user and membership repositories. */
import java.util.UUID;
import org.serwin.auth_server.enums.MembershipRole;

public interface OrgAccounts {
    /** Throw a 403 unless this user is an admin. Returns the admin's user id. */
    UUID requireAdmin(UUID orgId, String username);

    UUID accountId(UUID orgId);

    String organizationName(UUID orgId);

    /**
     * Add the invited person to the organization and return their user id.
     * For an existing user, never change their password.
     */
    UUID addMember(UUID orgId, String email, String fullName, String rawPassword, MembershipRole role);
}