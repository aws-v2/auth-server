package org.serwin.auth_server.repository.org;



import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.serwin.auth_server.entities.org.staff.OrganizationMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrganizationMemberRepository extends JpaRepository<OrganizationMember, UUID> {

    Optional<OrganizationMember> findByOrganizationIdAndUserId(UUID organizationId, UUID userId);
}