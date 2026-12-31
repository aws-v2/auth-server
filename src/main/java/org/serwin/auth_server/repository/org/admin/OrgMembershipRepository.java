package org.serwin.auth_server.repository.org.admin;


import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.serwin.auth_server.entities.org.OrgMembership;
import org.serwin.auth_server.enums.MembershipRole;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrgMembershipRepository extends JpaRepository<OrgMembership, UUID> {

    boolean existsByOrganizationIdAndUserId(UUID organizationId, UUID userId);

    boolean existsByOrganizationIdAndUserIdAndRole(UUID organizationId, UUID userId, MembershipRole role);

    Optional<OrgMembership> findByOrganizationIdAndUserId(UUID organizationId, UUID userId);

    List<OrgMembership> findAllByOrganizationId(UUID organizationId);

    List<OrgMembership> findAllByUserId(UUID userId);

    Optional<OrgMembership> findByIdAndOrganizationId(UUID id, UUID organizationId);

boolean existsByOrganizationIdAndUserIdAndStatusAndRoleIn(
        UUID organizationId, UUID userId, MemberStatus status, Collection<MembershipRole> roles);
}