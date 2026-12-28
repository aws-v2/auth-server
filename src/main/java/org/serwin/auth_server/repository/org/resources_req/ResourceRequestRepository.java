package org.serwin.auth_server.repository.org.resources_req;
import java.util.List;
import java.util.Optional;

import org.serwin.auth_server.entities.org.resources_req.RequestStatus;
import org.serwin.auth_server.entities.org.resources_req.ResourceRequest;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface ResourceRequestRepository extends JpaRepository<ResourceRequest, String> {

    List<ResourceRequest> findByOrganizationIdAndRequestedByOrderBySubmittedAtDesc(String orgId, String userId);

    Optional<ResourceRequest> findByIdAndOrganizationIdAndRequestedBy(String id, String orgId, String userId);

    // One conditional update, so a request reviewed in the meantime is not overwritten
    @Modifying(clearAutomatically = true)
    @Query("""
        update ResourceRequest r set r.status = :to
        where r.id = :id and r.organizationId = :orgId and r.requestedBy = :userId and r.status = :from
        """)
    int changeStatus(@Param("id") String id, @Param("orgId") String orgId, @Param("userId") String userId,
                     @Param("from") RequestStatus from, @Param("to") RequestStatus to);
}
