package org.serwin.auth_server.service.org.compute;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.serwin.auth_server.dto.org.staff.compute.ComputeCapabilitiesDto;
import org.serwin.auth_server.dto.org.staff.compute.ComputeInstanceDto;
import org.serwin.auth_server.dto.org.staff.compute.ComputeSummaryDto;
import org.serwin.auth_server.dto.org.staff.compute.MyComputeResponse;
import org.serwin.auth_server.dto.org.staff.overview.AllocationDto;
import org.serwin.auth_server.entities.org.compute.ComputeInstance;
import org.serwin.auth_server.entities.org.staff.MemberAllocation;
import org.serwin.auth_server.entities.org.staff.OrgActivity;
import org.serwin.auth_server.entities.org.staff.OrgResource;
import org.serwin.auth_server.entities.org.staff.OrganizationMember;
import org.serwin.auth_server.enums.MembershipStatus;
import org.serwin.auth_server.enums.org.compute.ComputeAction;
import org.serwin.auth_server.enums.org.compute.PermissionCodes;
// import org.serwin.auth_server.enums.org.compute.ResourceStatus;
import org.serwin.auth_server.enums.org.staff.ActivityStatus;
import org.serwin.auth_server.enums.org.staff.AllocationKey;
import org.serwin.auth_server.enums.org.staff.ResourceType;
import org.serwin.auth_server.repository.org.MemberAllocationRepository;
import org.serwin.auth_server.repository.org.OrgActivityRepository;
import org.serwin.auth_server.repository.org.OrgResourceRepository;
import org.serwin.auth_server.repository.org.compute.ComputeInstanceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import  org.serwin.auth_server.entities.org.compute.MemberPermissions;
import org.serwin.auth_server.enums.org.staff.ResourceStatus;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class MyComputeService {

    private static final List<AllocationKey> COMPUTE_KEYS =
            List.of(AllocationKey.CPU_HOURS, AllocationKey.GPU_HOURS, AllocationKey.ACTIVE_VMS);

    private final OrgMemberResolver resolver;
    private final PermissionService permissionService;
    private final OrgResourceRepository resourceRepository;
    private final ComputeInstanceRepository computeRepository;
    private final MemberAllocationRepository allocationRepository;
    private final OrgActivityRepository activityRepository;
    private final ComputeGateway gateway;
    private final TransactionTemplate tx;

    private record Prepared(UUID resourceId, UUID memberId, String name, String externalId, ResourceStatus previousStatus) {}

    /* ---------------- read ---------------- */

    @Transactional(readOnly = true)
    public MyComputeResponse getMyCompute(UUID userId, UUID organizationId) {
        OrganizationMember member = resolver.resolve(userId, organizationId, false);
        MemberPermissions perms = permissionService.load(member);
        UUID me = member.getId();

        List<OrgResource> resources = resourceRepository.findMyCompute(organizationId, me);
        Map<UUID, ComputeInstance> details = computeRepository
                .findAllById(resources.stream().map(OrgResource::getId).toList())
                .stream().collect(Collectors.toMap(ComputeInstance::getResourceId, Function.identity()));

        Map<AllocationKey, MemberAllocation> allocs = allocationsOf(organizationId, me);
        long active = resourceRepository.countMyActiveCompute(organizationId, me);
        boolean suspended = member.getStatus() == MembershipStatus.SUSPENDED;

        List<ComputeInstanceDto> instances = resources.stream()
                .filter(r -> details.containsKey(r.getId()))
                .map(r -> {
                    ComputeInstance c = details.get(r.getId());
                    String blocked = r.getStatus() == ResourceStatus.STOPPED
                            ? startBlockedReason(suspended, c.getGpuCount() > 0, allocs, active).orElse(null)
                            : null;
                    return ComputeInstanceDto.from(r, c, me, blocked);
                })
                .toList();

        ComputeSummaryDto summary = new ComputeSummaryDto(
                instances.size(),
                instances.stream().filter(i -> i.status().equals("running")).count(),
                instances.stream().filter(i -> i.status().equals("stopped")).count(),
                instances.stream().filter(i -> i.gpuCount() > 0).count());

        List<AllocationDto> allocations = COMPUTE_KEYS.stream()
                .map(allocs::get)
                .filter(a -> a != null && a.getAllocated().signum() > 0)
                .map(AllocationDto::from)
                .toList();

        ComputeCapabilitiesDto caps = new ComputeCapabilitiesDto(
                perms.can(PermissionCodes.VM_START), perms.can(PermissionCodes.VM_STOP),
                perms.can(PermissionCodes.VM_PROVISION), perms.can(PermissionCodes.VM_GPU_PROVISION));

        return new MyComputeResponse(summary, instances, allocations, caps);
    }

    /* ---------------- actions ---------------- */

    public ComputeInstanceDto start(UUID userId, UUID organizationId, UUID resourceId) {
        return act(ComputeAction.START, userId, organizationId, resourceId);
    }

    public ComputeInstanceDto stop(UUID userId, UUID organizationId, UUID resourceId) {
        return act(ComputeAction.STOP, userId, organizationId, resourceId);
    }

    private ComputeInstanceDto act(ComputeAction action, UUID userId, UUID organizationId, UUID resourceId) {
        // 1) validate and mark STARTING/STOPPING, committed before we call out
        Prepared p = tx.execute(s -> prepare(action, userId, organizationId, resourceId));

        // 2) the slow call to the compute service, outside any DB transaction
        ResourceStatus result;
        try {
            result = action == ComputeAction.START ? gateway.start(p.externalId()) : gateway.stop(p.externalId());
        } catch (RuntimeException ex) {
            log.error("Compute gateway failed action={} resource={}", action, resourceId, ex);
            tx.executeWithoutResult(s -> finish(action, p, p.previousStatus(), false));
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "The compute service could not " + verb(action) + " this VM. Please try again in a moment.");
        }

        // 3) record the result
        return tx.execute(s -> finish(action, p, result, true));
    }

    private Prepared prepare(ComputeAction action, UUID userId, UUID organizationId, UUID resourceId) {
        OrganizationMember member = resolver.resolve(userId, organizationId, true);
        UUID me = member.getId();

        OrgResource r = resourceRepository.findForUpdate(resourceId, organizationId)
                .orElseThrow(MyComputeService::notFound);
        boolean mine = me.equals(r.getCreatedByMemberId()) || me.equals(r.getAssignedToMemberId());
        if (!mine || r.getResourceType() != ResourceType.COMPUTE || r.getStatus() == ResourceStatus.DELETED) {
            throw notFound();   // someone else's VM looks the same as a missing one
        }
        ComputeInstance c = computeRepository.findById(resourceId).orElseThrow(MyComputeService::notFound);

        MemberPermissions perms = permissionService.load(member);
        String needed = action == ComputeAction.START ? PermissionCodes.VM_START : PermissionCodes.VM_STOP;
        if (!perms.can(needed)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You don't have permission to " + verb(action) + " VMs.");
        }

        ResourceStatus required = action == ComputeAction.START ? ResourceStatus.STOPPED : ResourceStatus.RUNNING;
        if (r.getStatus() != required) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This VM is " + r.getStatus().name().toLowerCase(Locale.ROOT) + " and can't be " + verb(action) + "ed right now.");
        }
        if (r.getExternalId() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This VM isn't fully provisioned yet.");
        }

        if (action == ComputeAction.START) {
            long active = resourceRepository.countMyActiveCompute(organizationId, me);
            startBlockedReason(false, c.getGpuCount() > 0, allocationsOf(organizationId, me), active)
                    .ifPresent(reason -> { throw new ResponseStatusException(HttpStatus.CONFLICT, reason); });
        }

        ResourceStatus previous = r.getStatus();
        r.setStatus(action == ComputeAction.START ? ResourceStatus.STARTING : ResourceStatus.STOPPING);
        resourceRepository.save(r);
        return new Prepared(r.getId(), me, r.getName(), r.getExternalId(), previous);
    }

    private ComputeInstanceDto finish(ComputeAction action, Prepared p, ResourceStatus status, boolean ok) {
        OrgResource r = resourceRepository.findById(p.resourceId()).orElseThrow(MyComputeService::notFound);
        ComputeInstance c = computeRepository.findById(p.resourceId()).orElseThrow(MyComputeService::notFound);

        r.setStatus(status);
        if (ok && action == ComputeAction.START) c.setLaunchedAt(Instant.now());
        resourceRepository.save(r);
        computeRepository.save(c);

        String verbPast = action == ComputeAction.START ? "started" : "stopped";
        activityRepository.save(OrgActivity.builder()
                .id(UUID.randomUUID())
                .organizationId(r.getOrganizationId())
                .actorMemberId(p.memberId())
                .resourceId(r.getId())
                .resourceType(ResourceType.COMPUTE)
                .title(ok ? "Virtual machine " + verbPast : "Virtual machine failed to " + verb(action))
                .description(ok ? p.name() + " was " + verbPast + "." : p.name() + " could not be " + verbPast + ".")
                .status(ok ? ActivityStatus.COMPLETED : ActivityStatus.FAILED)
                .build());

        return ComputeInstanceDto.from(r, c, p.memberId(), null);
    }

    /* ---------------- helpers ---------------- */

    private Map<AllocationKey, MemberAllocation> allocationsOf(UUID organizationId, UUID memberId) {
        return allocationRepository
                .findByOrganizationIdAndMemberIdAndResourceKeyIn(organizationId, memberId, COMPUTE_KEYS)
                .stream().collect(Collectors.toMap(MemberAllocation::getResourceKey, Function.identity()));
    }

    /** Permission is checked elsewhere. This is the allocation half: limits and budgets. */
    private Optional<String> startBlockedReason(boolean suspended, boolean gpu,
                                                Map<AllocationKey, MemberAllocation> allocs, long activeVms) {
        if (suspended) return Optional.of("Your access is suspended.");

        MemberAllocation vms = allocs.get(AllocationKey.ACTIVE_VMS);
        if (vms == null || vms.getAllocated().signum() == 0) return Optional.of("You don't have a VM allocation yet.");
        if (BigDecimal.valueOf(activeVms).compareTo(vms.getAllocated()) >= 0) {
            return Optional.of("You've reached your limit of " + vms.getAllocated().stripTrailingZeros().toPlainString() + " running VMs.");
        }
        if (exhausted(allocs.get(AllocationKey.CPU_HOURS))) return Optional.of("You have no CPU hours left.");
        if (gpu && exhausted(allocs.get(AllocationKey.GPU_HOURS))) return Optional.of("You have no GPU hours left.");
        return Optional.empty();
    }

    private static boolean exhausted(MemberAllocation a) {
        return a == null || a.getAllocated().signum() == 0 || a.getUsed().compareTo(a.getAllocated()) >= 0;
    }

    private static String verb(ComputeAction action) { return action == ComputeAction.START ? "start" : "stop"; }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Virtual machine not found");
    }
}