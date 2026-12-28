-- 1. Transitional states, so two clicks can't start the same VM twice.
--    (If your constraint has a different name, check it with \d org_resources)
ALTER TABLE org_resources DROP CONSTRAINT org_resources_status_check;
ALTER TABLE org_resources ADD CONSTRAINT org_resources_status_check CHECK (status IN
    ('PROVISIONING', 'RUNNING', 'STOPPED', 'AVAILABLE', 'FAILED', 'DELETED', 'STARTING', 'STOPPING'));

-- 2. VM details, 1:1 with org_resources (the generic table stays generic)
CREATE TABLE compute_instances (
    resource_id   UUID PRIMARY KEY REFERENCES org_resources (id) ON DELETE CASCADE,
    vcpu          INTEGER      NOT NULL CHECK (vcpu > 0),
    memory_gb     NUMERIC(7,1) NOT NULL CHECK (memory_gb > 0),
    disk_gb       INTEGER      NOT NULL CHECK (disk_gb > 0),
    gpu_count     INTEGER      NOT NULL DEFAULT 0 CHECK (gpu_count >= 0),
    gpu_model     VARCHAR(60),
    image_name    VARCHAR(80)  NOT NULL,
    private_ip    VARCHAR(45),
    public_ip     VARCHAR(45),
    region        VARCHAR(40)  NOT NULL,
    launched_at   TIMESTAMPTZ,
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- 3. Permission grants (service.resource.action). Admins are implicitly allowed everything.
CREATE TABLE member_permission_grants (
    id                    UUID PRIMARY KEY,
    organization_id       UUID        NOT NULL REFERENCES organizations (id),
    member_id             UUID        NOT NULL REFERENCES organization_members (id),
    permission            VARCHAR(80) NOT NULL CHECK (permission ~ '^[a-z0-9]+(\.[a-z0-9]+)+$'),
    granted_by_member_id  UUID REFERENCES organization_members (id),
    granted_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at            TIMESTAMPTZ,
    CONSTRAINT uq_member_permission UNIQUE (member_id, permission)
);