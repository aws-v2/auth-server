package org.serwin.auth_server.repository.org.lambda;


import org.serwin.auth_server.entities.org.lambda.FunctionInvocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface FunctionInvocationRepository extends JpaRepository<FunctionInvocation, UUID> {
    long countByOrganizationIdAndInvokedAtGreaterThanEqual(UUID organizationId, Instant since);

    long countByFunctionIdAndInvokedAtGreaterThanEqual(UUID functionId, Instant since);

    Optional<FunctionInvocation> findFirstByFunctionIdOrderByInvokedAtDesc(UUID functionId);
}
