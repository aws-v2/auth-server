package org.serwin.auth_server.service.org;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.serwin.auth_server.dto.org.admin.members.AdminOrgMembershipResponse;
import org.serwin.auth_server.dto.org.admin.members.CreateOrgRequest;
import org.serwin.auth_server.dto.org.staff.profile.OrgMembershipResponse;
import org.serwin.auth_server.entities.Account;
import org.serwin.auth_server.entities.org.Membership;
import org.serwin.auth_server.entities.org.Organization;
import org.serwin.auth_server.entities.org.staff.OrganizationMember;
import org.serwin.auth_server.enums.AccountStatus;
import org.serwin.auth_server.enums.AccountType;
import org.serwin.auth_server.enums.MembershipRole;
import org.serwin.auth_server.enums.MembershipStatus;
import org.serwin.auth_server.repository.AccountRepository;
import org.serwin.auth_server.repository.MembershipRepository;
import org.serwin.auth_server.repository.org.OrganizationMemberRepository;
import org.serwin.auth_server.repository.org.OrganizationRepository;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrgService {

    private static final Set<String> RESERVED_SLUGS = Set.of(
            "admin", "api", "app", "auth", "billing", "console", "docs", "login",
            "serwin", "settings", "status", "support", "www");

    private final AccountRepository accountRepository;
    private final OrganizationRepository organizationRepository;
    private final MembershipRepository membershipRepository; 
    private final OrganizationMemberRepository organizationMemberRepository;

    @Transactional(readOnly = true)
    public List<AdminOrgMembershipResponse> listOrganizationsForOwner(UUID ownerUserId) {
        return organizationRepository.findMembershipsByOwnerUserId(ownerUserId, MembershipStatus.ACTIVE);
    }

    @Transactional
    public OrgMembershipResponse createOrganization(UUID ownerUserId, CreateOrgRequest request) {
        if (RESERVED_SLUGS.contains(request.slug())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This slug is reserved. Choose another one.");
        }
        if (organizationRepository.existsBySlugIgnoreCase(request.slug())) {
            throw slugTaken();
        }

        UUID accountId = UUID.randomUUID();
        Account account = Account.builder()
                .id(accountId)
                .type(AccountType.ORGANIZATION)
                .status(AccountStatus.ACTIVE)
                .build();
        accountRepository.saveAndFlush(account);

        Organization org = Organization.builder()
                .id(UUID.randomUUID())
                .accountId(accountId)
                .ownerUserId(ownerUserId)
                .name(request.name())
                .slug(request.slug())
                .description(request.description())
                .companySize(request.size())
                .domain(request.domain())
                .build();

        try {
            organizationRepository.saveAndFlush(org);
        } catch (DataIntegrityViolationException ex) {
            // Lost a race on the slug; anything else is a real error
            if (isSlugViolation(ex)) throw slugTaken();
            throw ex;
        }

        Membership ownerMembership = Membership.builder()
                .id(UUID.randomUUID())
                .accountId(accountId)
                .userId(ownerUserId)
                .role(MembershipRole.ORG_ADMIN)
                .status(MembershipStatus.ACTIVE)
                .build();
        membershipRepository.saveAndFlush(ownerMembership);

        log.info("Organization created id={} accountId={} slug={} owner={}",
                org.getId(), accountId, org.getSlug(), ownerUserId);



       OrganizationMember ownerOrgMembership = OrganizationMember.builder()
        .id(UUID.randomUUID())
        .organizationId(org.getId())
        .userId(ownerUserId)
        .role(MembershipRole.ORG_ADMIN)
        .status(MembershipStatus.ACTIVE)
        .build();
organizationMemberRepository.save(ownerOrgMembership);

        return OrgMembershipResponse.from(org, account, "org_admin");
    }

    private static ResponseStatusException slugTaken() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "That slug is already taken. Choose another one.");
    }

    private static boolean isSlugViolation(DataIntegrityViolationException ex) {
        String msg = NestedExceptionUtils.getMostSpecificCause(ex).getMessage();
        return msg != null && msg.contains("uq_organizations_slug_lower");
    }
}