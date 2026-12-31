package org.serwin.auth_server.entities.org.database;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.UpdateTimestamp;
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
@Table(name = "database_instances")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class DatabaseInstance {
    @Id
    @Column(name = "resource_id")
    private UUID resourceId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DatabaseEngine engine;

    @Column(nullable = false, length = 20) private String version;

    @Column(name = "size_class", nullable = false, length = 40) private String sizeClass;

    @Column(nullable = false) private int vcpu;

    @Column(name = "memory_gb", nullable = false, precision = 7, scale = 1)
    private BigDecimal memoryGb;

    @Column(name = "storage_allocated_gb", nullable = false, precision = 10, scale = 1)
    private BigDecimal storageAllocatedGb;

    @Column(name = "storage_used_gb", nullable = false, precision = 10, scale = 1)
    private BigDecimal storageUsedGb;

    @Column(length = 253) private String host;

    @Column(nullable = false) private int port;

    @Column(name = "database_name", nullable = false, length = 63) private String databaseName;

    @Column(nullable = false, length = 63) private String username;

    @Column(nullable = false) private boolean tls;

    @Column(nullable = false, length = 40) private String region;

    @Column(name = "backup_retention_days", nullable = false) private int backupRetentionDays;

    @Column(name = "backup_window", length = 40) private String backupWindow;

    @Column(name = "maintenance_window", length = 60) private String maintenanceWindow;

    @Column(name = "last_backup_at") private Instant lastBackupAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}