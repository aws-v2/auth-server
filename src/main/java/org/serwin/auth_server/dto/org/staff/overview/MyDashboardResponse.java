package org.serwin.auth_server.dto.org.staff.overview;

import java.util.List;

import org.serwin.auth_server.dto.org.staff.overview.ActivityDto;
import org.serwin.auth_server.dto.org.staff.overview.AllocationDto;
import org.serwin.auth_server.dto.org.staff.overview.RequestDto;
import org.serwin.auth_server.dto.org.staff.overview.ResourceCountsDto;


public record MyDashboardResponse(
        ResourceCountsDto resources,
        List<AllocationDto> allocations,
        List<RequestDto> requests,
        List<ActivityDto> activities) {}

 