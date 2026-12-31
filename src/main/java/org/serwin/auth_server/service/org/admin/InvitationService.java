package org.serwin.auth_server.service.org.admin;


import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

import org.serwin.auth_server.dto.org.admin.members.AcceptInvitationRequest;
import org.serwin.auth_server.dto.org.admin.members.InvitationResponse;
import org.serwin.auth_server.entities.org.OrgInvitation;
import org.serwin.auth_server.enums.MembershipRole;
import org.serwin.auth_server.repository.org.admin.OrgInvitationRepository;
import org.serwin.auth_server.service.EmailService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import  org.serwin.auth_server.service.org.admin.OrgAccounts;

@Service
public class InvitationService {
    private final OrgInvitationRepository invitations;
    private final OrgAccounts accounts;
    private final EmailService emailService;
    private final SecureRandom random = new SecureRandom();

    public InvitationService(OrgInvitationRepository invitations, OrgAccounts accounts, EmailService emailService) {
        this.invitations = invitations;
        this.accounts = accounts;
        this.emailService = emailService;
    }

    @Transactional
    public InvitationResponse invite(String orgId, String adminName, String rawEmail) {
        UUID uuidOrgId = UUID.fromString(orgId);

        accounts.requireAdmin(uuidOrgId, adminName);
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);


        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
UUID adminId = accounts.requireAdmin(UUID.fromString(orgId), adminName);
        // Inviting the same address again replaces the old link
        OrgInvitation invitation = invitations.findByOrganizationIdAndEmail(uuidOrgId, email)
                .orElseGet(OrgInvitation::new);
        invitation.setOrganizationId(uuidOrgId);
        invitation.setEmail(email);
        invitation.setInvitedBy(adminId);
        invitation.setTokenHash(hash(token));
        invitation.setExpiresAt(Instant.now().plus(7, ChronoUnit.DAYS));
        invitation.setAcceptedAt(null);
        OrgInvitation saved = invitations.save(invitation);

        emailService.sendInvitationEmail(email, accounts.organizationName(UUID.fromString(orgId)), token);
        return new InvitationResponse(String.valueOf(saved.getId()), email);
    }

    @Transactional
    public void accept(AcceptInvitationRequest request) {
        OrgInvitation invitation = invitations.findByTokenHash(hash(request.token()))
                .filter(i -> i.getAcceptedAt() == null && i.getExpiresAt().isAfter(Instant.now()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "This invitation is invalid or has expired."));

        accounts.addMember(invitation.getOrganizationId(), invitation.getEmail(),
                request.fullName().trim(), request.password(), MembershipRole.ORG_STAFF);
        invitation.setAcceptedAt(Instant.now());
    }

    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}