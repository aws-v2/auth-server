package org.serwin.auth_server.service.org.compute;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.serwin.auth_server.entities.org.staff.OrganizationMember;
import org.serwin.auth_server.enums.MembershipRole;
import org.serwin.auth_server.enums.MembershipStatus;
import org.serwin.auth_server.enums.org.OrgStatus;
import org.serwin.auth_server.repository.org.OrganizationMemberRepository;
import org.serwin.auth_server.repository.org.OrganizationRepository;
import org.serwin.auth_server.repository.org.compute.MemberPermissionGrantRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import  org.serwin.auth_server.entities.org.compute.MemberPermissions;
import lombok.RequiredArgsConstructor;


@Service
@RequiredArgsConstructor
public class PermissionService {

    private final MemberPermissionGrantRepository grantRepository;

    @Transactional(readOnly = true)
    public MemberPermissions load(OrganizationMember member) {
        boolean admin = member.getRole() == MembershipRole.ORG_ADMIN;   // admins are implicitly allowed everything
        Set<String> granted = admin
                ? Set.of()
                : new HashSet<>(grantRepository.findActivePermissions(member.getId(), Instant.now()));
        return new MemberPermissions(admin, granted);
    }
}