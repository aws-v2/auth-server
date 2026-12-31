package org.serwin.auth_server.dto.org.staff.functions;


public record FunctionSummaryDto(
        long total,
        long active,
        long inactive,
        long failed,
        long invocations30d,
        long runtimes
) {}