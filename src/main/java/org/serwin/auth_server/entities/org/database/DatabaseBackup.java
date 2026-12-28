package org.serwin.auth_server.entities.org.database;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.serwin.auth_server.enums.org.databases.BackupKind;
import org.serwin.auth_server.enums.org.databases.BackupStatus;
import org.serwin.auth_server.enums.org.databases.DatabaseEngine;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Getter;
@Entity
@Table(name = "database_backups")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class DatabaseBackup {
    @Id private UUID id;

    @Column(name = "database_id", nullable = false, updatable = false)
    private UUID databaseId;

    @Column(name = "size_gb", nullable = false, precision = 10, scale = 2)
    private BigDecimal sizeGb;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BackupStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private BackupKind kind;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}