CREATE TABLE IF NOT EXISTS organization_members (
    id               UUID PRIMARY KEY,
    organization_id  UUID NOT NULL REFERENCES organizations (id),
    user_id          UUID NOT NULL REFERENCES users (id),
    role             VARCHAR(20) NOT NULL CHECK (role IN ('ORG_ADMIN', 'ORG_STAFF')),
    status           VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'PENDING', 'SUSPENDED')),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_org_member UNIQUE (organization_id, user_id)
);

CREATE TABLE IF NOT EXISTS member_allocations (
    id               UUID PRIMARY KEY,
    organization_id  UUID NOT NULL REFERENCES organizations (id),
    member_id        UUID NOT NULL REFERENCES organization_members (id),
    resource_key     VARCHAR(30) NOT NULL CHECK (resource_key IN
        ('CPU_HOURS', 'GPU_HOURS', 'ACTIVE_VMS', 'DATABASES', 'STORAGE_GB', 'SAGEMAKER_PROJECTS')),
    allocated        NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (allocated >= 0),
    used             NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (used >= 0),
    version          BIGINT NOT NULL DEFAULT 0,
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_member_allocation UNIQUE (member_id, resource_key)
);

CREATE TABLE  IF NOT EXISTS org_resources (
    id                     UUID PRIMARY KEY,
    organization_id        UUID NOT NULL REFERENCES organizations (id),
    resource_type          VARCHAR(20) NOT NULL CHECK (resource_type IN ('COMPUTE', 'DATABASE', 'STORAGE', 'FUNCTION', 'AI_ML')),
    name                   VARCHAR(120) NOT NULL,
    external_id            VARCHAR(100),             -- id in the service that owns it (EC2, S3, RDS, ...)
    status                 VARCHAR(20) NOT NULL CHECK (status IN
        ('PROVISIONING', 'RUNNING', 'STOPPED', 'AVAILABLE', 'FAILED', 'DELETED')),
    created_by_member_id   UUID REFERENCES organization_members (id),
    assigned_to_member_id  UUID REFERENCES organization_members (id),
    created_at             TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_org_resources_creator  ON org_resources (organization_id, created_by_member_id)  WHERE status <> 'DELETED';
CREATE INDEX IF NOT EXISTS idx_org_resources_assignee ON org_resources (organization_id, assigned_to_member_id) WHERE status <> 'DELETED';

CREATE TABLE member_resource_requests (
    id                        UUID PRIMARY KEY,
    organization_id           UUID NOT NULL REFERENCES organizations (id),
    requested_by_member_id    UUID NOT NULL REFERENCES organization_members (id),
    title                     VARCHAR(160) NOT NULL,
    resource_type             VARCHAR(20) NOT NULL CHECK (resource_type IN ('COMPUTE', 'DATABASE', 'STORAGE', 'FUNCTION', 'AI_ML')),
    justification             TEXT,
    status                    VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN
        ('PENDING', 'APPROVED', 'REJECTED', 'PROVISIONING', 'CANCELLED')),
    decided_at                TIMESTAMPTZ,
    created_at                TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_member_requests ON member_resource_requests (organization_id, requested_by_member_id, created_at DESC);

CREATE TABLE IF NOT EXISTS org_activities (
    id               UUID PRIMARY KEY,
    organization_id  UUID NOT NULL REFERENCES organizations (id),
    actor_member_id  UUID REFERENCES organization_members (id),
    resource_id      UUID REFERENCES org_resources (id),
    resource_type    VARCHAR(20) CHECK (resource_type IN ('COMPUTE', 'DATABASE', 'STORAGE', 'FUNCTION', 'AI_ML')),
    title            VARCHAR(160) NOT NULL,
    description      VARCHAR(400),
    status           VARCHAR(20) NOT NULL DEFAULT 'COMPLETED' CHECK (status IN ('COMPLETED', 'PENDING', 'QUEUED', 'FAILED')),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_org_activities_actor    ON org_activities (organization_id, actor_member_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_org_activities_resource ON org_activities (organization_id, resource_id, created_at DESC);