package org.serwin.auth_server.repository.org;

import java.util.List;
import java.util.UUID;

import org.serwin.auth_server.entities.org.staff.MemberResourceRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


public interface MemberResourceRequestRepository extends JpaRepository<MemberResourceRequest, UUID> {

    // Newest first. The Pageable (e.g. PageRequest.of(0, 10)) limits the result size.
    List<MemberResourceRequest> findByOrganizationIdAndRequestedByMemberIdOrderByCreatedAtDesc(
            UUID organizationId, UUID requestedByMemberId, Pageable pageable);
}