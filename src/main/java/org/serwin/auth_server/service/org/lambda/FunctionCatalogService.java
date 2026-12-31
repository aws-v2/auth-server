package org.serwin.auth_server.service.org.lambda;

import lombok.RequiredArgsConstructor;
import org.serwin.auth_server.entities.org.lambda.FunctionInvocation;
import org.serwin.auth_server.entities.org.lambda.FunctionRecord;
import org.serwin.auth_server.repository.org.lambda.FunctionInvocationRepository;
import org.serwin.auth_server.repository.org.lambda.FunctionRecordRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FunctionCatalogService {

    private final FunctionRecordRepository functions;
    private final FunctionInvocationRepository invocations;

    public List<FunctionRecord> findOrganizationFunctions(UUID organizationId) {
        return functions.findByOrganizationIdOrderByNameAsc(organizationId);
    }

    public long countInvocationsSince(UUID organizationId, Instant since) {
        return invocations.countByOrganizationIdAndInvokedAtGreaterThanEqual(organizationId, since);
    }

    public long countFunctionInvocationsSince(UUID functionId, Instant since) {
        return invocations.countByFunctionIdAndInvokedAtGreaterThanEqual(functionId, since);
    }

    public Instant findLastInvocation(UUID functionId) {
        return invocations.findFirstByFunctionIdOrderByInvokedAtDesc(functionId)
                .map(FunctionInvocation::getInvokedAt)
                .orElse(null);
    }
}