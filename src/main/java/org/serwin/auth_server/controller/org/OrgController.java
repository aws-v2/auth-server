package org.serwin.auth_server.controller.org;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.serwin.auth_server.dto.org.admin.members.AcceptInvitationRequest;
import org.serwin.auth_server.dto.org.admin.members.AdminOrgMembershipResponse;
import org.serwin.auth_server.dto.org.admin.members.FounderInvitationRequest;
import org.serwin.auth_server.dto.org.admin.members.InvitationResponse;
import org.serwin.auth_server.dto.org.staff.overview.MyDashboardResponse;
import org.serwin.auth_server.dto.org.staff.profile.OrgMembershipResponse;
import org.serwin.auth_server.entities.User;
import org.serwin.auth_server.repository.UserRepository;
import org.serwin.auth_server.service.org.OrgService;
import org.serwin.auth_server.service.org.admin.InvitationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.CacheControl;

import org.springframework.web.bind.annotation.PathVariable;
import org.serwin.auth_server.service.org.staff.MyDashboardService;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/org")
@RequiredArgsConstructor
@Slf4j
public class OrgController {

    private final OrgService orgService;
    private final UserRepository userRepository;
private final MyDashboardService myDashboardService;
 private final InvitationService service;

  

    @GetMapping
    public ResponseEntity<List<AdminOrgMembershipResponse>> listOrganizations(
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
            Authentication authentication) {

        UUID requestedUserId = parseUserIdHeader(userIdHeader);
        UUID authenticatedUserId = currentUserId(authentication);
        if (!authenticatedUserId.equals(requestedUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only list your own organizations");
        }
        return ResponseEntity.ok(orgService.listOrganizationsForOwner(requestedUserId));
    }

    @PostMapping
    public ResponseEntity<OrgMembershipResponse> registerOrganization(
            @Valid @RequestBody org.serwin.auth_server.dto.org.admin.members.CreateOrgRequest request,
            Authentication authentication) {

        UUID ownerId = currentUserId(authentication);
        OrgMembershipResponse response = orgService.createOrganization(ownerId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    private UUID parseUserIdHeader(String userIdHeader) {
        if (userIdHeader == null || userIdHeader.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing X-User-Id header");
        }
        try {
            return UUID.fromString(userIdHeader.trim());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid X-User-Id header");
        }
    }

    private UUID currentUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || authentication.getName() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not authenticated");
        }
        // JwtAuthenticationFilter sets the authenticated principal's username to the user's email
        User user = userRepository.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        return user.getId();
    }



    @GetMapping("/{organizationId}/me/dashboard")
public ResponseEntity<MyDashboardResponse> getMyDashboard(
        @PathVariable UUID organizationId,
        Authentication authentication) {

    UUID userId = currentUserId(authentication);
    return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())   // personal data, never cache
            .body(myDashboardService.getMyDashboard(userId, organizationId));
}






    @PostMapping("/{orgId}/invitations")
    @ResponseStatus(HttpStatus.CREATED)
    public InvitationResponse invite(@PathVariable("orgId") String orgId,
                                     @Valid @RequestBody FounderInvitationRequest body, Principal admin) {
        return service.invite(orgId, admin.getName(), body.email());
    }

    // Public: the invited person is not signed in yet
    @PostMapping("/invitations/accept")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void accept(@Valid @RequestBody AcceptInvitationRequest body) {
        service.accept(body);
    }
}