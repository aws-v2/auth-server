package org.serwin.auth_server.dto.org.staff.databases;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import org.serwin.auth_server.entities.org.database.DatabaseInstance;
import org.serwin.auth_server.entities.org.staff.OrgResource;

public record DatabaseSummaryDto(
        UUID id, String name, String engine, String version, String status, String sizeClass,
        int vcpu, BigDecimal memoryGb, BigDecimal storageAllocatedGb, BigDecimal storageUsedGb,
        String host, int port, String region,
        boolean createdByMe, boolean assignedToMe, Instant lastBackupAt, Instant createdAt) {

    /** The host is only sent to members who may connect. */
    public static DatabaseSummaryDto from(OrgResource r, DatabaseInstance i, UUID memberId, boolean canConnect) {
        return new DatabaseSummaryDto(
                r.getId(), r.getName(), i.getEngine().name().toLowerCase(Locale.ROOT), i.getVersion(),
                r.getStatus().name().toLowerCase(Locale.ROOT), i.getSizeClass(),
                i.getVcpu(), i.getMemoryGb(), i.getStorageAllocatedGb(), i.getStorageUsedGb(),
                canConnect ? i.getHost() : null, i.getPort(), i.getRegion(),
                memberId.equals(r.getCreatedByMemberId()), memberId.equals(r.getAssignedToMemberId()),
                i.getLastBackupAt(), r.getCreatedAt());
    }
}