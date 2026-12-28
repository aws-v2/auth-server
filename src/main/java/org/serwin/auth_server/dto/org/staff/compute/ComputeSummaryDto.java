package org.serwin.auth_server.dto.org.staff.compute;

public record ComputeSummaryDto(long total, long running, long stopped, long gpu) {}
