package org.serwin.auth_server.dto.org.staff.databases;


import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.serwin.auth_server.entities.org.database.DatabaseBackup;
import org.serwin.auth_server.entities.org.database.DatabaseInstance;
import org.serwin.auth_server.entities.org.staff.OrgResource;

public record DatabaseDetailsDto(
        UUID id, String name, String engine, String version, String status, String sizeClass,
        int vcpu, BigDecimal memoryGb, BigDecimal storageAllocatedGb, BigDecimal storageUsedGb,
        String host, int port, String region,
        boolean createdByMe, boolean assignedToMe, Instant lastBackupAt, Instant createdAt,
        String databaseName, String username, boolean tls, boolean canConnect,
        int connections, int maxConnections, double cpuPercent, double memoryPercent, boolean metricsAvailable,
        int backupRetentionDays, String backupWindow, String maintenanceWindow,
        List<DatabaseBackupDto> backups) {

    public static DatabaseDetailsDto from(OrgResource r, DatabaseInstance i, UUID memberId, boolean canConnect,
                                          Optional<DatabaseMetrics> metrics, List<DatabaseBackup> backups) {
        DatabaseMetrics m = metrics.orElse(new DatabaseMetrics(0, 0, 0, 0));
        return new DatabaseDetailsDto(
                r.getId(), r.getName(), i.getEngine().name().toLowerCase(Locale.ROOT), i.getVersion(),
                r.getStatus().name().toLowerCase(Locale.ROOT), i.getSizeClass(),
                i.getVcpu(), i.getMemoryGb(), i.getStorageAllocatedGb(), i.getStorageUsedGb(),
                canConnect ? i.getHost() : null, i.getPort(), i.getRegion(),
                memberId.equals(r.getCreatedByMemberId()), memberId.equals(r.getAssignedToMemberId()),
                i.getLastBackupAt(), r.getCreatedAt(),
                canConnect ? i.getDatabaseName() : null, canConnect ? i.getUsername() : null,
                i.isTls(), canConnect,
                m.connections(), m.maxConnections(), m.cpuPercent(), m.memoryPercent(), metrics.isPresent(),
                i.getBackupRetentionDays(), i.getBackupWindow(), i.getMaintenanceWindow(),
                backups.stream().map(DatabaseBackupDto::from).toList());
    }
}