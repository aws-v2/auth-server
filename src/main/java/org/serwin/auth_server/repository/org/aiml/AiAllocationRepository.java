package org.serwin.auth_server.repository.org.aiml;
import java.util.Optional;

import org.serwin.auth_server.entities.org.aiml.AiAllocation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiAllocationRepository extends JpaRepository<AiAllocation, String> {
    Optional<AiAllocation> findByOrganizationIdAndUserId(String organizationId, String userId);
}
