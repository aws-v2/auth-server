package org.serwin.auth_server.dto.org.staff.databases;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import org.serwin.auth_server.entities.org.database.DatabaseBackup;

public record DatabaseBackupDto(UUID id, Instant createdAt, BigDecimal sizeGb, String status, String kind) {
    public static DatabaseBackupDto from(DatabaseBackup b) {
        return new DatabaseBackupDto(b.getId(), b.getCreatedAt(), b.getSizeGb(),
                b.getStatus().name().toLowerCase(Locale.ROOT), b.getKind().name().toLowerCase(Locale.ROOT));
    }
}