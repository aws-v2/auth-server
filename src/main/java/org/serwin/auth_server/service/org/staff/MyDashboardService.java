package org.serwin.auth_server.service.org.staff;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.serwin.auth_server.dto.org.staff.overview.ActivityDto;
import org.serwin.auth_server.dto.org.staff.overview.AllocationDto;
import org.serwin.auth_server.dto.org.staff.overview.MyDashboardResponse;
import org.serwin.auth_server.dto.org.staff.overview.RequestDto;
import org.serwin.auth_server.dto.org.staff.overview.ResourceCountsDto;
import org.serwin.auth_server.entities.org.staff.OrganizationMember;
import org.serwin.auth_server.enums.MembershipStatus;
import org.serwin.auth_server.enums.org.OrgStatus;
// import org.serwin.auth_server.enums.org.staff.MemberStatus;
import org.serwin.auth_server.enums.org.staff.ResourceType;
import org.serwin.auth_server.repository.org.MemberAllocationRepository;
import org.serwin.auth_server.repository.org.MemberResourceRequestRepository;
import org.serwin.auth_server.repository.org.OrgActivityRepository;
import org.serwin.auth_server.repository.org.OrgResourceRepository;
import org.serwin.auth_server.repository.org.OrganizationMemberRepository;
import org.serwin.auth_server.repository.org.OrganizationRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;          
 

@Service
@RequiredArgsConstructor
public class MyDashboardService {

    private static final int RECENT_LIMIT = 10;

    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final OrgResourceRepository resourceRepository;
    private final MemberAllocationRepository allocationRepository;
    private final MemberResourceRequestRepository requestRepository;
    private final OrgActivityRepository activityRepository;

    @Transactional(readOnly = true)
    public MyDashboardResponse getMyDashboard(UUID userId, UUID organizationId) {
        UUID memberId = requireMember(userId, organizationId).getId();
        Pageable recent = PageRequest.of(0, RECENT_LIMIT);

        List<RequestDto> requests = requestRepository
                .findByOrganizationIdAndRequestedByMemberIdOrderByCreatedAtDesc(organizationId, memberId, recent)
                .stream().map(RequestDto::from).toList();

        List<ActivityDto> activities = activityRepository
                .findRecentForMember(organizationId, memberId, recent)
                .stream().map(ActivityDto::from).toList();

        return new MyDashboardResponse(
                resourceCounts(organizationId, memberId),
                allocations(organizationId, memberId),
                requests,
                activities);
    }

    private OrganizationMember requireMember(UUID userId, UUID organizationId) {
        OrganizationMember member = memberRepository.findByOrganizationIdAndUserId(organizationId, userId)
                .filter(m -> m.getStatus() != MembershipStatus.PENDING)
                .orElseThrow(MyDashboardService::notFound);

        if (!organizationRepository.existsByIdAndStatusNot(organizationId, OrgStatus.CLOSED)) {
            throw notFound();
        }
        return member;
    }

    private ResourceCountsDto resourceCounts(UUID organizationId, UUID memberId) {
        Map<ResourceType, Long> byType = new EnumMap<>(ResourceType.class);
        resourceRepository.countVisibleByType(organizationId, memberId)
                .forEach(c -> byType.put(c.getResourceType(), c.getTotal()));

        return new ResourceCountsDto(
                byType.getOrDefault(ResourceType.COMPUTE, 0L),
                byType.getOrDefault(ResourceType.DATABASE, 0L),
                byType.getOrDefault(ResourceType.STORAGE, 0L),
                byType.getOrDefault(ResourceType.FUNCTION, 0L),
                byType.getOrDefault(ResourceType.AI_ML, 0L));
    }

    private List<AllocationDto> allocations(UUID organizationId, UUID memberId) {
        return allocationRepository
                .findByOrganizationIdAndMemberIdAndAllocatedGreaterThan(organizationId, memberId, BigDecimal.ZERO)
                .stream()
                .sorted(Comparator.comparing(a -> a.getResourceKey().ordinal()))
                .map(AllocationDto::from)
                .toList();
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Organization not found");
    }
}