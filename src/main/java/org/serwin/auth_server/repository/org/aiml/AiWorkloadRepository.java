package org.serwin.auth_server.repository.org.aiml;

import java.util.List;
import java.util.Optional;

import org.serwin.auth_server.entities.org.aiml.AiWorkload;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AiWorkloadRepository extends JpaRepository<AiWorkload, String> {

    @Query("""
        select w from AiWorkload w
        where w.organizationId = :orgId and (w.createdBy = :userId or w.assignedTo = :userId)
        order by w.updatedAt desc
        """)
    List<AiWorkload> findVisible(@Param("orgId") String orgId, @Param("userId") String userId);

    @Query("""
        select w from AiWorkload w
        where w.id = :id and w.organizationId = :orgId
          and (w.createdBy = :userId or w.assignedTo = :userId)
        """)
    Optional<AiWorkload> findVisibleById(
        @Param("id") String id, @Param("orgId") String orgId, @Param("userId") String userId);
}
