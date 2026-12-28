ALTER TABLE organizations ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE';
ALTER TABLE organizations ADD CONSTRAINT ck_organizations_status
    CHECK (status IN ('ACTIVE', 'SUSPENDED', 'CLOSED'));