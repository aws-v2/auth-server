package org.serwin.auth_server.service.org.admin;


import java.util.Locale;
import java.util.UUID;

import org.serwin.auth_server.entities.User;
import org.serwin.auth_server.entities.org.OrgMembership;
import org.serwin.auth_server.entities.org.Organization;
import org.serwin.auth_server.enums.MembershipRole;
import org.serwin.auth_server.repository.UserRepository;
import org.serwin.auth_server.repository.org.OrganizationRepository;
import org.serwin.auth_server.repository.org.admin.OrgMembershipRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrgAccountsImpl implements OrgAccounts {
    private final UserRepository users;
    private final OrganizationRepository organizations;
    private final OrgMembershipRepository memberships;
    private final PasswordEncoder passwordEncoder;

    public OrgAccountsImpl(UserRepository users, OrganizationRepository organizations,
                           OrgMembershipRepository memberships, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.organizations = organizations;
        this.memberships = memberships;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public UUID requireAdmin(UUID orgId, String username) {
        return users.findByEmail(username)
                .map(User::getId)
                .filter(userId -> memberships.existsByOrganizationIdAndUserIdAndRole(
                        orgId, userId, MembershipRole.ORG_ADMIN))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Admin access required."));
    }

    @Override
    public UUID accountId(UUID orgId) {
        // Depends on what "account" means in your model
        throw new UnsupportedOperationException("accountId not implemented yet");
    }

    @Override
    @Transactional(readOnly = true)
    public String organizationName(UUID orgId) {
        return organizations.findById(orgId)
                .map(Organization::getName)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Organization not found."));
    }

    @Override
    @Transactional
    public UUID addMember(UUID orgId, String email, String fullName,
                          String rawPassword, MembershipRole role) {
        String normalized = email.trim().toLowerCase(Locale.ROOT);

        // Existing users keep their password and profile
        User user = users.findByEmail(normalized).orElseGet(() -> {
            User u = new User();
            u.setEmail(normalized);
            u.setUserName(normalized);
            u.setFullName(fullName);
            // u.setPasswordHash(passwordEncoder.encode(rawPassword));
            return users.save(u);
        });

        // Existing members keep their current role
        if (!memberships.existsByOrganizationIdAndUserId(orgId, user.getId())) {
            OrgMembership membership = new OrgMembership();
            membership.setOrganizationId(orgId);
            membership.setUserId(user.getId());
            membership.setRole(role);
            memberships.save(membership);
        }
        return user.getId();
    }
}