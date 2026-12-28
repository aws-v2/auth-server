package org.serwin.auth_server.repository.org;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// TODO adjust these four to wherever your classes actually live
import org.serwin.auth_server.enums.MembershipRole;
import org.serwin.auth_server.enums.MembershipStatus;
import org.serwin.auth_server.dto.org.admin.members.AdminOrgMembershipResponse;
import org.serwin.auth_server.entities.org.Organization;
import org.serwin.auth_server.enums.org.OrgStatus;

public interface OrganizationRepository extends JpaRepository<Organization, UUID> {

    boolean existsBySlug(String slug);

    boolean existsBySlugIgnoreCase(String slug);

    boolean existsByIdAndStatusNot(UUID id, OrgStatus status);

    /** Projection: the aliases in the query must match these getters. */
    interface MembershipRow {
        UUID getId();
        String getName();
        String getSlug();
        String getDomain();
        MembershipRole getRole();
    }

    @Query("""
            select o.id as id, o.name as name, o.slug as slug, o.domain as domain, m.role as role
            from OrganizationMember m, Organization o
            where o.id = m.organizationId
              and m.userId = :userId
              and m.status = :status
              and o.status <> :closed
            order by o.name asc
            """)
    List<MembershipRow> findMembershipRows(@Param("userId") UUID userId,
                                           @Param("status") MembershipStatus status,
                                           @Param("closed") OrgStatus closed);

    /** Same name and signature as before, so OrgService doesn't change. */
    default List<AdminOrgMembershipResponse> findMembershipsByOwnerUserId(UUID userId, MembershipStatus status) {
        return findMembershipRows(userId, status, OrgStatus.CLOSED).stream()
                .map(r -> new AdminOrgMembershipResponse(r.getId(), r.getName(), r.getSlug(), r.getDomain(), r.getRole()))
                .toList();
    }
}