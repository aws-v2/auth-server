package org.serwin.auth_server.repository.org;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.serwin.auth_server.entities.org.staff.OrgResource;
import org.serwin.auth_server.enums.org.staff.ResourceStatus;
import org.serwin.auth_server.enums.org.staff.ResourceType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;



public interface OrgResourceRepository extends JpaRepository<OrgResource, UUID> {

    /** Projection for countVisibleByType; the aliases in the query must match these getters. */
    interface TypeCount {
        ResourceType getResourceType();
        long getTotal();
    }

    /** Resources the member created or that were assigned to them. Deleted ones don't count. */
    @Query("""
            select r.resourceType as resourceType, count(r) as total
            from OrgResource r
            where r.organizationId = :organizationId
              and r.status <> org.serwin.auth_server.enums.org.staff.ResourceStatus.DELETED
              and (r.createdByMemberId = :memberId or r.assignedToMemberId = :memberId)
            group by r.resourceType
            """)
    List<TypeCount> countVisibleByType(@Param("organizationId") UUID organizationId,
                                       @Param("memberId") UUID memberId);

    /* ---------- My compute ---------- */

    @Query("""
            select r from OrgResource r
            where r.organizationId = :organizationId
              and r.resourceType = org.serwin.auth_server.enums.org.staff.ResourceType.COMPUTE
              and r.status <> org.serwin.auth_server.enums.org.staff.ResourceStatus.DELETED
              and (r.createdByMemberId = :memberId or r.assignedToMemberId = :memberId)
            order by r.createdAt desc
            """)
    List<OrgResource> findMyCompute(@Param("organizationId") UUID organizationId,
                                    @Param("memberId") UUID memberId);

    @Query("""
        select count(r) from OrgResource r
        where r.organizationId = :organizationId
          and r.resourceType = org.serwin.auth_server.enums.org.staff.ResourceType.COMPUTE
          and r.status = org.serwin.auth_server.enums.org.staff.ResourceStatus.RUNNING
          and (r.createdByMemberId = :memberId or r.assignedToMemberId = :memberId)
        """)
long countMyActiveCompute(@Param("organizationId") UUID organizationId,
                          @Param("memberId") UUID memberId);

    /** Row lock: a second click on the same VM waits, then sees the transitional state and gets a 409. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from OrgResource r where r.id = :id and r.organizationId = :organizationId")
    Optional<OrgResource> findForUpdate(@Param("id") UUID id,
                                        @Param("organizationId") UUID organizationId);






@Query("""
        select r from OrgResource r
        where r.organizationId = :organizationId
          and r.resourceType = :type
          and r.status <> :deleted
          and (r.createdByMemberId = :memberId or r.assignedToMemberId = :memberId)
        order by r.createdAt desc
        """)
List<OrgResource> findVisibleByType(@Param("organizationId") UUID organizationId,
                                    @Param("memberId") UUID memberId,
                                    @Param("type") ResourceType type,
                                    @Param("deleted") ResourceStatus deleted);

@Query("""
        select r from OrgResource r
        where r.id = :id
          and r.organizationId = :organizationId
          and r.resourceType = :type
          and r.status <> :deleted
          and (r.createdByMemberId = :memberId or r.assignedToMemberId = :memberId)
        """)
Optional<OrgResource> findVisibleById(@Param("id") UUID id,
                                      @Param("organizationId") UUID organizationId,
                                      @Param("memberId") UUID memberId,
                                      @Param("type") ResourceType type,
                                      @Param("deleted") ResourceStatus deleted);

default List<OrgResource> findMyDatabases(UUID organizationId, UUID memberId) {
    return findVisibleByType(organizationId, memberId, ResourceType.DATABASE, ResourceStatus.DELETED);
}

default Optional<OrgResource> findMyDatabase(UUID id, UUID organizationId, UUID memberId) {
    return findVisibleById(id, organizationId, memberId, ResourceType.DATABASE, ResourceStatus.DELETED);
}


                                      }