package org.serwin.auth_server.dto.org.staff.compute;



public record ComputeCapabilitiesDto(boolean canStart, boolean canStop, boolean canProvision, boolean canProvisionGpu) {}