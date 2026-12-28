package org.serwin.auth_server.repository.org.lambda;


import org.serwin.auth_server.entities.org.lambda.FunctionRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FunctionRecordRepository extends JpaRepository<FunctionRecord, UUID> {
    List<FunctionRecord> findByOrganizationIdOrderByNameAsc(UUID organizationId);
}