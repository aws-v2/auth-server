-- PostgreSQL. Rename V999 to your next Flyway version.
CREATE TABLE IF NOT EXISTS org_memberships (
    id              UUID PRIMARY KEY,
    organization_id UUID        NOT NULL,
    user_id         UUID        NOT NULL,
    role            VARCHAR(32) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uk_org_membership_org_user UNIQUE (organization_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_org_membership_user ON org_memberships (user_id);

-- Hibernate may have created a check that rejects ORG_FOUNDER
ALTER TABLE org_memberships DROP CONSTRAINT IF EXISTS org_memberships_role_check;

ALTER TABLE org_memberships
    ADD COLUMN IF NOT EXISTS status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE';

CREATE TABLE IF NOT EXISTS org_member_permissions (
    membership_id UUID        NOT NULL REFERENCES org_memberships (id) ON DELETE CASCADE,
    permission    VARCHAR(64) NOT NULL,
    PRIMARY KEY (membership_id, permission)
);

-- Mark each founder. Adjust to however you record who created an organization:
-- UPDATE org_memberships m SET role = 'ORG_FOUNDER'
--   FROM organizations o
--  WHERE o.id = m.organization_id AND o.owner_id = m.user_id;
