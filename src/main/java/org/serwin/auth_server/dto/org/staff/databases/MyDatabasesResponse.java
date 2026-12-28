package org.serwin.auth_server.dto.org.staff.databases;


import java.util.List;

import org.serwin.auth_server.dto.org.staff.overview.AllocationDto;

public record MyDatabasesResponse(
        List<DatabaseSummaryDto> databases,
        List<AllocationDto> allocations,
        DatabaseCapabilitiesDto capabilities) {}

