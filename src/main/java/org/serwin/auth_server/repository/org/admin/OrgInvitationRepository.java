package org.serwin.auth_server.repository.org.admin;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;

import org.serwin.auth_server.entities.org.OrgInvitation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

// Change OrgInvitation and the String id type to match your entity
public interface OrgInvitationRepository extends JpaRepository<OrgInvitation, String> {
    Optional<OrgInvitation> findByOrganizationIdAndEmail(UUID organizationId, String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE) // one link cannot be accepted twice at once
    Optional<OrgInvitation> findByTokenHash(String tokenHash);
}