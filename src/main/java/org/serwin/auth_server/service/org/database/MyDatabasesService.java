package org.serwin.auth_server.service.org.database;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.serwin.auth_server.dto.org.staff.compute.ComputeInstanceDto;
import org.serwin.auth_server.dto.org.staff.compute.MyComputeResponse;
import org.serwin.auth_server.dto.org.staff.databases.DatabaseDetailsDto;
import org.serwin.auth_server.dto.org.staff.databases.DatabaseMetrics;
import org.serwin.auth_server.dto.org.staff.databases.DatabaseSummaryDto;
import org.serwin.auth_server.dto.org.staff.databases.MyDatabasesResponse;
import org.serwin.auth_server.dto.org.staff.overview.AllocationDto;
import org.serwin.auth_server.entities.org.compute.MemberPermissions;
import org.serwin.auth_server.entities.org.database.DatabaseBackup;
import org.serwin.auth_server.entities.org.database.DatabaseInstance;
import org.serwin.auth_server.entities.org.staff.OrgResource;
import org.serwin.auth_server.entities.org.staff.OrganizationMember;
import org.serwin.auth_server.enums.MembershipStatus;
import org.serwin.auth_server.enums.org.compute.PermissionCodes;
import org.serwin.auth_server.enums.org.staff.AllocationKey;
import org.serwin.auth_server.enums.org.staff.ResourceStatus;
import org.serwin.auth_server.repository.org.MemberAllocationRepository;
import org.serwin.auth_server.repository.org.OrgResourceRepository;
import org.serwin.auth_server.repository.org.databases.DatabaseBackupRepository;
import org.serwin.auth_server.repository.org.databases.DatabaseInstanceRepository;
import org.serwin.auth_server.service.org.compute.MyComputeService;
import org.serwin.auth_server.service.org.compute.OrgMemberResolver;
import org.serwin.auth_server.service.org.compute.PermissionService;
import org.serwin.auth_server.service.org.database.MyDatabasesService;
import org.serwin.auth_server.util.org.CurrentUserResolver;
import org.serwin.auth_server.util.org.SecurityUtils;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import   org.serwin.auth_server.dto.org.staff.databases.DatabaseCapabilitiesDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MyDatabasesService {

    private static final List<AllocationKey> DB_KEYS = List.of(AllocationKey.DATABASES, AllocationKey.STORAGE_GB);

    private final OrgMemberResolver resolver;
    private final PermissionService permissionService;
    private final OrgResourceRepository resourceRepository;
    private final DatabaseInstanceRepository instanceRepository;
    private final DatabaseBackupRepository backupRepository;
    private final MemberAllocationRepository allocationRepository;
    private final DatabaseGateway gateway;

    /** The list is a pure DB read, so one read-only transaction is fine. */
    @Transactional(readOnly = true)
    public org.serwin.auth_server.dto.org.staff.databases.MyDatabasesResponse getMyDatabases(UUID userId, UUID organizationId) {
        OrganizationMember member = resolver.resolve(userId, organizationId, false);
        MemberPermissions perms = permissionService.load(member);
        UUID me = member.getId();
        boolean canConnect = canConnect(member, perms);

        List<OrgResource> resources = resourceRepository.findMyDatabases(organizationId, me);
        Map<UUID, DatabaseInstance> details = instanceRepository
                .findAllById(resources.stream().map(OrgResource::getId).toList())
                .stream().collect(Collectors.toMap(DatabaseInstance::getResourceId, Function.identity()));

        List<DatabaseSummaryDto> databases = resources.stream()
                .filter(r -> details.containsKey(r.getId()))
                .map(r -> DatabaseSummaryDto.from(r, details.get(r.getId()), me, canConnect))
                .toList();

        List<AllocationDto> allocations = allocationRepository
                .findByOrganizationIdAndMemberIdAndResourceKeyIn(organizationId, me, DB_KEYS).stream()
                .filter(a -> a.getAllocated().signum() > 0)
                .sorted(Comparator.comparing(a -> a.getResourceKey().ordinal()))
                .map(AllocationDto::from)
                .toList();

        return new MyDatabasesResponse(databases, allocations,
                new DatabaseCapabilitiesDto(perms.can(PermissionCodes.DB_PROVISION), canConnect));
    }

    /**
     * Not @Transactional on purpose: the metrics call goes to another service and must not hold
     * a database connection while it waits. Each repository call is its own short transaction.
     */
    public DatabaseDetailsDto getMyDatabase(UUID userId, UUID organizationId, UUID databaseId) {
        OrganizationMember member = resolver.resolve(userId, organizationId, false);
        UUID me = member.getId();

        // A database that isn't yours looks exactly like one that doesn't exist
        OrgResource resource = resourceRepository.findMyDatabase(databaseId, organizationId, me)
                .orElseThrow(MyDatabasesService::notFound);
        DatabaseInstance instance = instanceRepository.findById(databaseId)
                .orElseThrow(MyDatabasesService::notFound);

        boolean canConnect = canConnect(member, permissionService.load(member));
        List<DatabaseBackup> backups = backupRepository.findTop10ByDatabaseIdOrderByCreatedAtDesc(databaseId);

        // Live numbers only make sense for a database that is up
        Optional<DatabaseMetrics> metrics =
                resource.getStatus() == ResourceStatus.AVAILABLE && resource.getExternalId() != null
                        ? gateway.metrics(resource.getExternalId())
                        : Optional.empty();

        return DatabaseDetailsDto.from(resource, instance, me, canConnect, metrics, backups);
    }

    /** Suspended members can still see their databases but not how to reach them. */
    private static boolean canConnect(OrganizationMember member, MemberPermissions perms) {
        return member.getStatus() != MembershipStatus.SUSPENDED && perms.can(PermissionCodes.DB_CONNECT);
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Database not found");
    }
}