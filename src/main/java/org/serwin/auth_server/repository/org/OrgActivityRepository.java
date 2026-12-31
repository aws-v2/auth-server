

package org.serwin.auth_server.repository.org;

import java.util.List;
import java.util.UUID;

import org.serwin.auth_server.entities.org.staff.OrgActivity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;



public interface OrgActivityRepository extends JpaRepository<OrgActivity, UUID> {

    /** Things the member did, plus anything that happened to resources they created or were assigned */
    @Query("""
            select a from OrgActivity a
            where a.organizationId = :organizationId
              and (a.actorMemberId = :memberId
                   or a.resourceId in (
                        select r.id from OrgResource r
                        where r.organizationId = :organizationId
                          and (r.createdByMemberId = :memberId or r.assignedToMemberId = :memberId)))
            order by a.createdAt desc
            """)
    List<OrgActivity> findRecentForMember(@Param("organizationId") UUID organizationId,
                                          @Param("memberId") UUID memberId,
                                          Pageable pageable);
}