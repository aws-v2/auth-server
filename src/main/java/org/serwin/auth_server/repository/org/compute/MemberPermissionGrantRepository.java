package org.serwin.auth_server.repository.org.compute;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.serwin.auth_server.entities.org.compute.ComputeInstance;
import org.serwin.auth_server.entities.org.compute.MemberPermissionGrant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface MemberPermissionGrantRepository extends JpaRepository<MemberPermissionGrant, UUID> {

    @Query("""
            select g.permission from MemberPermissionGrant g
            where g.memberId = :memberId and (g.expiresAt is null or g.expiresAt > :now)
            """)
    List<String> findActivePermissions(@Param("memberId") UUID memberId, @Param("now") Instant now);
}