package org.serwin.auth_server.repository;

import org.junit.jupiter.api.Test;
import org.serwin.auth_server.dto.org.admin.members.AdminOrgMembershipResponse;
// import org.serwin.auth_server.dto.org.OrgMembershipResponse;
import org.serwin.auth_server.entities.User;
import org.serwin.auth_server.entities.org.OrgInvitation;
import org.serwin.auth_server.entities.org.Membership;
import org.serwin.auth_server.entities.org.Organization;
import org.serwin.auth_server.enums.InvitationStatus;
import org.serwin.auth_server.enums.MembershipRole;
import org.serwin.auth_server.enums.MembershipStatus;
import org.serwin.auth_server.repository.org.OrganizationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class AccountDomainRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MembershipRepository membershipRepository;

    @Autowired
    private InvitationRepository invitationRepository;

    @Autowired
    private OrganizationRepository organizationRepository;

    @Test
    void findsUserCaseInsensitivelyAndSupportsMembershipAndInvitationLookups() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("Mike@example.com");
        user.setPassword("hashed-password");
        userRepository.saveAndFlush(user);

        assertThat(userRepository.findByEmailIgnoreCase("mike@EXAMPLE.com"))
                .get()
                .extracting(User::getId)
                .isEqualTo(user.getId());

        UUID accountId = UUID.randomUUID();
        Membership membership = Membership.builder()
                .id(UUID.randomUUID())
                .accountId(accountId)
                .userId(user.getId())
                .role(MembershipRole.ORG_ADMIN)
                .status(MembershipStatus.ACTIVE)
                .joinedAt(Instant.now())
                .build();
        membershipRepository.saveAndFlush(membership);

        assertThat(membershipRepository.findByAccountIdAndUserId(accountId, user.getId()))
                .contains(membership);
        assertThat(membershipRepository.countByAccountIdAndRoleAndStatus(
                accountId, MembershipRole.ORG_ADMIN, MembershipStatus.ACTIVE))
                .isEqualTo(1);

        String tokenHash = "f".repeat(64);
        OrgInvitation invitation = OrgInvitation.builder()
                .id(UUID.randomUUID())
                .accountId(accountId)
                .email("invitee@example.com")
                .role(MembershipRole.ORG_STAFF)
                .tokenHash(tokenHash)
                .status(InvitationStatus.PENDING)
                .expiresAt(Instant.now().plusSeconds(3600))
                .invitedBy(user.getId())
                .createdAt(Instant.now())
                .build();
        invitationRepository.saveAndFlush(invitation);

        assertThat(invitationRepository.findByTokenHash(tokenHash)).contains(invitation);
    }

    @Test
    void listsOwnedOrganizationsAsOrgMembershipResponses() {
        User owner = new User();
        owner.setId(UUID.randomUUID());
        owner.setEmail("owner@example.com");
        owner.setPassword("hashed-password");
        userRepository.saveAndFlush(owner);

        UUID accountId = UUID.randomUUID();
        Organization org = Organization.builder()
                .id(UUID.randomUUID())
                .accountId(accountId)
                .ownerUserId(owner.getId())
                .name("NextGen Games")
                .slug("nextgen-games")
                .domain("nextgengames.com")
                .build();
        organizationRepository.saveAndFlush(org);

        Membership membership = Membership.builder()
                .id(UUID.randomUUID())
                .accountId(accountId)
                .userId(owner.getId())
                .role(MembershipRole.ORG_ADMIN)
                .status(MembershipStatus.ACTIVE)
                .joinedAt(Instant.now())
                .build();
        membershipRepository.saveAndFlush(membership);

        assertThat(organizationRepository.findMembershipsByOwnerUserId(owner.getId(), MembershipStatus.ACTIVE))
                .containsExactly(new AdminOrgMembershipResponse(
                        org.getId(),
                        "NextGen Games",
                        "nextgen-games",
                        "nextgengames.com",
                        "org_admin"
                ));
    }
}
