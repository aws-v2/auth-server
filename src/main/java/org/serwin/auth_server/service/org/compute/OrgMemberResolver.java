package org.serwin.auth_server.service.org.compute;
import java.util.UUID;
import org.serwin.auth_server.entities.org.staff.OrganizationMember;
import org.serwin.auth_server.enums.MembershipStatus;
import org.serwin.auth_server.enums.org.OrgStatus;
import org.serwin.auth_server.repository.org.OrganizationMemberRepository;
import org.serwin.auth_server.repository.org.OrganizationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
@Component
@RequiredArgsConstructor
public class OrgMemberResolver {

    private final OrganizationMemberRepository memberRepository;
    private final OrganizationRepository organizationRepository;

    /** Non-members and pending invitees get a 404, so nothing reveals that an org exists. */
    public OrganizationMember resolve(UUID userId, UUID organizationId, boolean requireActive) {
        OrganizationMember member = memberRepository.findByOrganizationIdAndUserId(organizationId, userId)
                .filter(m -> m.getStatus() != MembershipStatus.PENDING)
                .orElseThrow(OrgMemberResolver::notFound);

        if (!organizationRepository.existsByIdAndStatusNot(organizationId, OrgStatus.CLOSED)) throw notFound();

        if (requireActive && member.getStatus() == MembershipStatus.SUSPENDED) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your access is suspended.");
        }
        return member;
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Organization not found");
    }
}
