package org.serwin.auth_server.dto.org.staff.compute;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import org.serwin.auth_server.entities.org.compute.ComputeInstance;
import org.serwin.auth_server.entities.org.staff.OrgResource;

public record ComputeInstanceDto(
        UUID id, String name, String status,
        int vcpu, BigDecimal memoryGb, int diskGb, int gpuCount, String gpuModel,
        String image, String privateIp, String publicIp, String region,
        boolean createdByMe, boolean assignedToMe,
        Instant launchedAt, Instant createdAt,
        String startBlockedReason) {

    public static ComputeInstanceDto from(OrgResource r, ComputeInstance c, UUID memberId, String startBlockedReason) {
        return new ComputeInstanceDto(
                r.getId(), r.getName(), r.getStatus().name().toLowerCase(Locale.ROOT),
                c.getVcpu(), c.getMemoryGb(), c.getDiskGb(), c.getGpuCount(), c.getGpuModel(),
                c.getImageName(), c.getPrivateIp(), c.getPublicIp(), c.getRegion(),
                memberId.equals(r.getCreatedByMemberId()), memberId.equals(r.getAssignedToMemberId()),
                c.getLaunchedAt(), r.getCreatedAt(), startBlockedReason);
    }
}