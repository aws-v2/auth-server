package org.serwin.auth_server.repository;

import org.serwin.auth_server.entities.org.OrgInvitation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface InvitationRepository extends JpaRepository<OrgInvitation, UUID> {

    Optional<OrgInvitation> findByTokenHash(String tokenHash);
}
