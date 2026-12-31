-- 1. A status for databases under maintenance.
--    (If the constraint has a different name, check it with \d org_resources)
ALTER TABLE org_resources DROP CONSTRAINT org_resources_status_check;
ALTER TABLE org_resources ADD CONSTRAINT org_resources_status_check CHECK (status IN
    ('PROVISIONING', 'RUNNING', 'STOPPED', 'AVAILABLE', 'FAILED', 'DELETED',
     'STARTING', 'STOPPING', 'MAINTENANCE'));

-- 2. Database details, 1:1 with org_resources
CREATE TABLE IF NOT EXISTS database_instances (
    resource_id            UUID PRIMARY KEY REFERENCES org_resources (id) ON DELETE CASCADE,
    engine                 VARCHAR(20)  NOT NULL CHECK (engine IN ('POSTGRESQL', 'MYSQL', 'MONGODB')),
    version                VARCHAR(20)  NOT NULL,
    size_class             VARCHAR(40)  NOT NULL,
    vcpu                   INTEGER      NOT NULL CHECK (vcpu > 0),
    memory_gb              NUMERIC(7,1) NOT NULL CHECK (memory_gb > 0),
    storage_allocated_gb   NUMERIC(10,1) NOT NULL CHECK (storage_allocated_gb >= 0),
    storage_used_gb        NUMERIC(10,1) NOT NULL DEFAULT 0 CHECK (storage_used_gb >= 0),  -- kept in sync by metering
    host                   VARCHAR(253),
    port                   INTEGER      NOT NULL CHECK (port BETWEEN 1 AND 65535),
    database_name          VARCHAR(63)  NOT NULL,
    username               VARCHAR(63)  NOT NULL,
    tls                    BOOLEAN      NOT NULL DEFAULT TRUE,
    region                 VARCHAR(40)  NOT NULL,
    backup_retention_days  INTEGER      NOT NULL DEFAULT 7 CHECK (backup_retention_days >= 0),
    backup_window          VARCHAR(40),
    maintenance_window     VARCHAR(60),
    last_backup_at         TIMESTAMPTZ,
    updated_at             TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- 3. Backups
CREATE TABLE IF NOT EXISTS  database_backups (
    id           UUID PRIMARY KEY,
    database_id  UUID NOT NULL REFERENCES database_instances (resource_id) ON DELETE CASCADE,
    size_gb      NUMERIC(10,2) NOT NULL DEFAULT 0 CHECK (size_gb >= 0),
    status       VARCHAR(20) NOT NULL CHECK (status IN ('COMPLETED', 'RUNNING', 'FAILED')),
    kind         VARCHAR(20) NOT NULL CHECK (kind IN ('AUTOMATIC', 'MANUAL')),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_database_backups_db ON database_backups (database_id, created_at DESC);