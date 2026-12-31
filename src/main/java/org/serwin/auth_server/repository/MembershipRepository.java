package org.serwin.auth_server.repository;

import org.serwin.auth_server.entities.org.Membership;
import org.serwin.auth_server.enums.MembershipRole;
import org.serwin.auth_server.enums.MembershipStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface MembershipRepository extends JpaRepository<Membership, UUID> {

    Optional<Membership> findByAccountIdAndUserId(UUID accountId, UUID userId);

    long countByAccountIdAndRoleAndStatus(
            UUID accountId,
            MembershipRole role,
            MembershipStatus status
    );
}
