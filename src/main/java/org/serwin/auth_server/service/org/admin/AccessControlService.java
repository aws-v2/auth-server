package org.serwin.auth_server.service.org.admin;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;


import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

import org.serwin.auth_server.dto.org.admin.MemberResponse;
import org.serwin.auth_server.dto.org.admin.members.AcceptInvitationRequest;
import org.serwin.auth_server.dto.org.admin.members.InvitationResponse;
import org.serwin.auth_server.entities.org.OrgInvitation;
import org.serwin.auth_server.enums.MembershipRole;
import org.serwin.auth_server.enums.MembershipStatus;
import org.serwin.auth_server.repository.org.admin.OrgInvitationRepository;
import org.serwin.auth_server.repository.org.admin.OrgMembershipRepository;
import org.serwin.auth_server.service.EmailService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import  org.serwin.auth_server.service.org.admin.OrgAccounts;

import org.serwin.auth_server.entities.User;
import org.serwin.auth_server.entities.org.OrgMembership;
import org.serwin.auth_server.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccessControlService {
    private final OrgMembershipRepository memberships;
    private final UserRepository users;
    private final OrgAccounts accounts;

    public AccessControlService(OrgMembershipRepository memberships, UserRepository users,
                                OrgAccounts accounts) {
        this.memberships = memberships;
        this.users = users;
        this.accounts = accounts;
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> list(UUID orgId, String username) {
        accounts.requireAdmin(orgId, username);
        List<OrgMembership> found = memberships.findAllByOrganizationId(orgId);
        Map<UUID, User> byId = users
                .findAllById(found.stream().map(OrgMembership::getUserId).toList())
                .stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        return found.stream()
                .filter(m -> byId.containsKey(m.getUserId()))
                .map(m -> toResponse(m, byId.get(m.getUserId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public MemberResponse get(UUID orgId, UUID memberId, String username) {
        accounts.requireAdmin(orgId, username);
        return toResponse(find(orgId, memberId));
    }

    @Transactional
    public MemberResponse updatePermissions(UUID orgId, UUID memberId,
                                            Set<Permission> permissions, String username) {
        OrgMembership member = findEditable(orgId, memberId, username);
        member.getPermissions().clear();
        member.getPermissions().addAll(permissions);
        return toResponse(member);
    }

    @Transactional
    public MemberResponse updateStatus(UUID orgId, UUID memberId,
                                       MembershipStatus status, String username) {
        OrgMembership member = findEditable(orgId, memberId, username);
        member.setStatus(status);
        return toResponse(member);
    }

    private OrgMembership findEditable(UUID orgId, UUID memberId, String username) {
        UUID actorId = accounts.requireAdmin(orgId, username);
        OrgMembership target = find(orgId, memberId);

        if (target.getRole() == MembershipRole.ORG_ADMIN) {
            throw forbidden("The founder's access cannot be changed.");
        }
        if (target.getUserId().equals(actorId)) {
            throw forbidden("You cannot change your own access.");
        }
        if (target.getRole() == MembershipRole.ORG_ADMIN) {
            boolean founder = memberships.findByOrganizationIdAndUserId(orgId, actorId)
                    .map(m -> m.getRole() == MembershipRole.ORG_ADMIN)
                    .orElse(false);
            if (!founder) {
                throw forbidden("Only the founder can change an admin's access.");
            }
        }
        return target;
    }

    private OrgMembership find(UUID orgId, UUID memberId) {
        return memberships.findByIdAndOrganizationId(memberId, orgId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Member not found."));
    }

    private MemberResponse toResponse(OrgMembership m) {
        User user = users.findById(m.getUserId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "User not found."));
        return toResponse(m, user);
    }

    private static MemberResponse toResponse(OrgMembership m, User user) {
        String name = user.getFullName() == null || user.getFullName().isBlank()
                ? user.getEmail()
                : user.getFullName();
        String type = m.getRole() == MembershipRole.ORG_ADMIN ? "founder" : "associate";
        return new MemberResponse(m.getId(), name, user.getEmail(), type, m.getStatus(),
                m.getPermissions().stream().sorted().toList());
    }

    private static ResponseStatusException forbidden(String message) {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, message);
    }
}
