package org.serwin.auth_server.dto.org.staff.compute;

import java.util.List;

import org.serwin.auth_server.dto.org.staff.overview.AllocationDto;

public record MyComputeResponse(
        ComputeSummaryDto summary,
        List<ComputeInstanceDto> instances,
        List<AllocationDto> allocations,
        ComputeCapabilitiesDto capabilities) {}

 