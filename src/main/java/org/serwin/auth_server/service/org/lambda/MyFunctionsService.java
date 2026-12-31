package org.serwin.auth_server.service.org.lambda;

import lombok.RequiredArgsConstructor;
import org.serwin.auth_server.dto.org.staff.functions.FunctionCapabilitiesDto;
import org.serwin.auth_server.dto.org.staff.functions.FunctionDto;
import org.serwin.auth_server.dto.org.staff.functions.FunctionSummaryDto;
import org.serwin.auth_server.dto.org.staff.functions.MyFunctionsResponse;
import org.serwin.auth_server.entities.org.lambda.FunctionRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MyFunctionsService {

    private final FunctionCatalogService functionCatalogService;

    public MyFunctionsResponse getMyFunctions(UUID userId, UUID organizationId) {
        // TODO: reject users who are not active members of this organization
        boolean canViewMetrics = true; // TODO: replace with a permission check

        Instant since = Instant.now().minus(30, ChronoUnit.DAYS);

        List<FunctionDto> functions = functionCatalogService
                .findOrganizationFunctions(organizationId)
                .stream()
                .map(record -> toDto(record, userId, canViewMetrics, since))
                .toList();

        long runtimes = functions.stream()
                .map(FunctionDto::runtime)
                .filter(Objects::nonNull)
                .filter(runtime -> !runtime.isBlank())
                .distinct()
                .count();

        FunctionSummaryDto summary = new FunctionSummaryDto(
                functions.size(),
                countByStatus(functions, "active"),
                countByStatus(functions, "inactive"),
                countByStatus(functions, "failed"),
                canViewMetrics
                        ? functionCatalogService.countInvocationsSince(organizationId, since)
                        : 0,
                runtimes);

        return new MyFunctionsResponse(
                functions, summary, new FunctionCapabilitiesDto(canViewMetrics));
    }

    private long countByStatus(List<FunctionDto> functions, String status) {
        return functions.stream()
                .filter(f -> status.equalsIgnoreCase(f.status()))
                .count();
    }

    private FunctionDto toDto(
            FunctionRecord record, UUID userId, boolean canViewMetrics, Instant since) {

        Long invocations = canViewMetrics
                ? functionCatalogService.countFunctionInvocationsSince(record.getId(), since)
                : null;

        Instant lastInvokedAt = canViewMetrics
                ? functionCatalogService.findLastInvocation(record.getId())
                : null;

        return new FunctionDto(
                record.getId(),
                record.getOrganizationId(),
                record.getName(),
                record.getStatus(),
                record.getRuntime(),
                record.getVersion(),
                record.getHandler(),
                record.getMemoryMb(),
                record.getTimeoutSeconds(),
                invocations,
                lastInvokedAt,
                userId.equals(record.getCreatedBy()),
                userId.equals(record.getAssignedUserId()),
                record.getCreatedAt(),
                record.getUpdatedAt());
    }
}