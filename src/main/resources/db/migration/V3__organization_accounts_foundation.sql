-- Rollback note: Flyway migrations are forward-only here. Restore a pre-V3 backup,
-- or use a reviewed manual rollback that first preserves the backfilled account data.

CREATE TABLE accounts (
    id UUID PRIMARY KEY,
    type VARCHAR(16) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE organizations (
    id UUID PRIMARY KEY,
    account_id UUID NOT NULL,
    owner_user_id UUID NOT NULL,
    name VARCHAR(255) NOT NULL,
    slug VARCHAR(63) NOT NULL,
    domain VARCHAR(253),
    description VARCHAR(2000),
    company_size VARCHAR(16),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE memberships (
    id UUID PRIMARY KEY,
    account_id UUID NOT NULL,
    user_id UUID NOT NULL,
    role VARCHAR(16) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    joined_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    removed_at TIMESTAMPTZ
);

CREATE TABLE invitations (
    id UUID PRIMARY KEY,
    account_id UUID NOT NULL,
    email VARCHAR(255) NOT NULL,
    role VARCHAR(16) NOT NULL,
    token_hash CHAR(64) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    expires_at TIMESTAMPTZ NOT NULL,
    invited_by UUID NOT NULL,
    accepted_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    accepted_at TIMESTAMPTZ
);

ALTER TABLE users
    ADD COLUMN email_verified_at TIMESTAMPTZ,
    ADD COLUMN personal_account_id UUID;

CREATE TEMPORARY TABLE personal_account_backfill (
    user_id UUID PRIMARY KEY,
    account_id UUID NOT NULL UNIQUE
) ON COMMIT DROP;

INSERT INTO personal_account_backfill (user_id, account_id)
SELECT id, gen_random_uuid()
FROM users
WHERE personal_account_id IS NULL;

INSERT INTO accounts (id, type, status, created_at)
SELECT backfill.account_id,
       'PERSONAL',
       'ACTIVE',
       COALESCE(users.created_at, CURRENT_TIMESTAMP)
FROM personal_account_backfill backfill
JOIN users ON users.id = backfill.user_id;

UPDATE users
SET personal_account_id = backfill.account_id
FROM personal_account_backfill backfill
WHERE users.id = backfill.user_id;

INSERT INTO memberships (id, account_id, user_id, role, status, joined_at)
SELECT gen_random_uuid(),
       backfill.account_id,
       backfill.user_id,
       'OWNER',
       'ACTIVE',
       COALESCE(users.created_at, CURRENT_TIMESTAMP)
FROM personal_account_backfill backfill
JOIN users ON users.id = backfill.user_id;

-- The original verification timestamp was not recorded; true rows get migration time.
UPDATE users
SET email_verified_at = CURRENT_TIMESTAMP
WHERE email_verified = TRUE
  AND email_verified_at IS NULL;

COMMENT ON COLUMN users.email_verified_at IS
    'Verification time is unknown for backfilled users; verified legacy rows use migration time.';

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM users
        GROUP BY lower(email)
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION
            'Cannot create uq_users_email_lower: users contains duplicate emails when lowercased. Resolve duplicates before retrying V3.';
    END IF;
END;
$$;

ALTER TABLE accounts
    ADD CONSTRAINT ck_accounts_type
        CHECK (type IN ('PERSONAL', 'ORGANIZATION')),
    ADD CONSTRAINT ck_accounts_status
        CHECK (status IN ('ACTIVE', 'SUSPENDED', 'CLOSED'));

ALTER TABLE organizations
    ADD CONSTRAINT uq_organizations_account_id UNIQUE (account_id),
    ADD CONSTRAINT fk_organizations_account
        FOREIGN KEY (account_id) REFERENCES accounts (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_organizations_owner_user
        FOREIGN KEY (owner_user_id) REFERENCES users (id) ON DELETE RESTRICT,
    ADD CONSTRAINT ck_organizations_slug
        CHECK (slug ~ '^[a-z0-9][a-z0-9-]{1,61}[a-z0-9]$'),
    ADD CONSTRAINT ck_organizations_company_size
        CHECK (
            company_size IS NULL
            OR company_size IN (
                'SIZE_1_10',
                'SIZE_11_50',
                'SIZE_51_200',
                'SIZE_201_500',
                'SIZE_501_1000',
                'SIZE_1001_PLUS'
            )
        );

CREATE UNIQUE INDEX uq_organizations_slug_lower ON organizations (lower(slug));

ALTER TABLE memberships
    ADD CONSTRAINT uq_memberships_account_user UNIQUE (account_id, user_id),
    ADD CONSTRAINT fk_memberships_account
        FOREIGN KEY (account_id) REFERENCES accounts (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_memberships_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    ADD CONSTRAINT ck_memberships_role
        CHECK (role IN ('ORG_ADMIN', 'ORG_STAFF', 'OWNER')),
    ADD CONSTRAINT ck_memberships_status
        CHECK (status IN ('ACTIVE', 'REMOVED')),
    ADD CONSTRAINT ck_memberships_removed_at
        CHECK ((status = 'REMOVED') = (removed_at IS NOT NULL));

CREATE INDEX idx_memberships_user_id ON memberships (user_id);
CREATE UNIQUE INDEX uq_memberships_personal_owner_per_user
    ON memberships (user_id)
    WHERE role = 'OWNER';

ALTER TABLE invitations
    ADD CONSTRAINT uq_invitations_token_hash UNIQUE (token_hash),
    ADD CONSTRAINT fk_invitations_account
        FOREIGN KEY (account_id) REFERENCES accounts (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_invitations_invited_by
        FOREIGN KEY (invited_by) REFERENCES users (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_invitations_accepted_by
        FOREIGN KEY (accepted_by) REFERENCES users (id) ON DELETE RESTRICT,
    ADD CONSTRAINT ck_invitations_role
        CHECK (role IN ('ORG_ADMIN', 'ORG_STAFF')),
    ADD CONSTRAINT ck_invitations_status
        CHECK (status IN ('PENDING', 'ACCEPTED', 'REVOKED', 'EXPIRED')),
    ADD CONSTRAINT ck_invitations_token_hash
        CHECK (token_hash ~ '^[A-Fa-f0-9]{64}$'),
    ADD CONSTRAINT ck_invitations_normalized_email
        CHECK (email = lower(btrim(email)));

CREATE UNIQUE INDEX uq_invitations_pending_account_email
    ON invitations (account_id, email)
    WHERE status = 'PENDING';

ALTER TABLE users
    ADD CONSTRAINT uq_users_personal_account_id UNIQUE (personal_account_id),
    ADD CONSTRAINT fk_users_personal_account
        FOREIGN KEY (personal_account_id) REFERENCES accounts (id) ON DELETE RESTRICT;

CREATE UNIQUE INDEX uq_users_email_lower ON users (lower(email));

CREATE OR REPLACE FUNCTION auth_validate_user_personal_account_type()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF NEW.personal_account_id IS NOT NULL
       AND NOT EXISTS (
           SELECT 1
           FROM accounts
           WHERE id = NEW.personal_account_id
             AND type = 'PERSONAL'
       ) THEN
        RAISE EXCEPTION 'personal_account_id must reference a PERSONAL account';
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_users_personal_account_type
    BEFORE INSERT OR UPDATE OF personal_account_id ON users
    FOR EACH ROW
    EXECUTE FUNCTION auth_validate_user_personal_account_type();

CREATE OR REPLACE FUNCTION auth_validate_membership_account_type()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    account_type VARCHAR(16);
BEGIN
    SELECT type INTO account_type
    FROM accounts
    WHERE id = NEW.account_id;

    IF account_type = 'PERSONAL' AND NEW.role <> 'OWNER' THEN
        RAISE EXCEPTION 'PERSONAL accounts only allow OWNER memberships';
    ELSIF account_type = 'ORGANIZATION' AND NEW.role = 'OWNER' THEN
        RAISE EXCEPTION 'OWNER memberships are only valid on PERSONAL accounts';
    END IF;

    IF account_type = 'PERSONAL'
       AND NOT EXISTS (
           SELECT 1
           FROM users
           WHERE id = NEW.user_id
             AND personal_account_id = NEW.account_id
       ) THEN
        RAISE EXCEPTION 'A PERSONAL account OWNER must match users.personal_account_id';
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_memberships_account_type
    BEFORE INSERT OR UPDATE OF account_id, user_id, role ON memberships
    FOR EACH ROW
    EXECUTE FUNCTION auth_validate_membership_account_type();

CREATE OR REPLACE FUNCTION auth_validate_invitation_account_type()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM accounts
        WHERE id = NEW.account_id
          AND type = 'ORGANIZATION'
    ) THEN
        RAISE EXCEPTION 'Invitations are only valid for ORGANIZATION accounts';
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_invitations_account_type
    BEFORE INSERT OR UPDATE OF account_id, role ON invitations
    FOR EACH ROW
    EXECUTE FUNCTION auth_validate_invitation_account_type();

CREATE OR REPLACE FUNCTION auth_assert_organization_owner_membership(target_account_id UUID)
RETURNS VOID
LANGUAGE plpgsql
AS $$
DECLARE
    organization_owner_id UUID;
BEGIN
    SELECT owner_user_id INTO organization_owner_id
    FROM organizations
    WHERE account_id = target_account_id;

    IF organization_owner_id IS NOT NULL
       AND NOT EXISTS (
           SELECT 1
           FROM memberships
           WHERE account_id = target_account_id
             AND user_id = organization_owner_id
             AND role = 'ORG_ADMIN'
             AND status = 'ACTIVE'
       ) THEN
        RAISE EXCEPTION 'An organization owner must have an ACTIVE ORG_ADMIN membership';
    END IF;
END;
$$;

CREATE OR REPLACE FUNCTION auth_assert_personal_account_membership(target_account_id UUID)
RETURNS VOID
LANGUAGE plpgsql
AS $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM accounts
        WHERE id = target_account_id
          AND type = 'PERSONAL'
    )
       AND NOT EXISTS (
           SELECT 1
           FROM users
           JOIN memberships
             ON memberships.user_id = users.id
            AND memberships.account_id = target_account_id
            AND memberships.role = 'OWNER'
            AND memberships.status = 'ACTIVE'
           WHERE users.personal_account_id = target_account_id
       ) THEN
        RAISE EXCEPTION 'A PERSONAL account must have one matching user and ACTIVE OWNER membership';
    END IF;
END;
$$;

CREATE OR REPLACE FUNCTION auth_enforce_membership_invariants()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    active_admin_count BIGINT;
BEGIN
    IF TG_OP <> 'INSERT' THEN
        PERFORM auth_assert_organization_owner_membership(OLD.account_id);
        PERFORM auth_assert_personal_account_membership(OLD.account_id);
    END IF;

    IF TG_OP <> 'DELETE' THEN
        PERFORM auth_assert_organization_owner_membership(NEW.account_id);
        PERFORM auth_assert_personal_account_membership(NEW.account_id);
    END IF;

    IF TG_OP = 'DELETE' THEN
        IF OLD.role = 'ORG_ADMIN' AND OLD.status = 'ACTIVE'
           AND EXISTS (
               SELECT 1 FROM accounts
               WHERE id = OLD.account_id AND type = 'ORGANIZATION'
           ) THEN
            SELECT COUNT(*) INTO active_admin_count
            FROM memberships
            WHERE account_id = OLD.account_id
              AND role = 'ORG_ADMIN'
              AND status = 'ACTIVE';

            IF active_admin_count = 0 THEN
                RAISE EXCEPTION 'An organization account must retain an ACTIVE ORG_ADMIN';
            END IF;
        END IF;
    ELSIF TG_OP = 'UPDATE'
       AND OLD.role = 'ORG_ADMIN'
       AND OLD.status = 'ACTIVE'
       AND (
           NEW.role <> 'ORG_ADMIN'
           OR NEW.status <> 'ACTIVE'
           OR NEW.account_id <> OLD.account_id
       )
       AND EXISTS (
           SELECT 1 FROM accounts
           WHERE id = OLD.account_id AND type = 'ORGANIZATION'
       ) THEN
        SELECT COUNT(*) INTO active_admin_count
        FROM memberships
        WHERE account_id = OLD.account_id
          AND role = 'ORG_ADMIN'
          AND status = 'ACTIVE';

        IF active_admin_count = 0 THEN
            RAISE EXCEPTION 'An organization account must retain an ACTIVE ORG_ADMIN';
        END IF;
    END IF;

    RETURN NULL;
END;
$$;

-- The service layer must also lock the account row with SELECT ... FOR UPDATE before
-- checking admin removals/demotions, to avoid races between concurrent admin changes.
CREATE CONSTRAINT TRIGGER trg_memberships_invariants
    AFTER INSERT OR UPDATE OR DELETE ON memberships
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW
    EXECUTE FUNCTION auth_enforce_membership_invariants();

CREATE OR REPLACE FUNCTION auth_enforce_organization_owner_membership()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    PERFORM auth_assert_organization_owner_membership(NEW.account_id);
    RETURN NULL;
END;
$$;

CREATE CONSTRAINT TRIGGER trg_organizations_owner_membership
    AFTER INSERT OR UPDATE ON organizations
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW
    EXECUTE FUNCTION auth_enforce_organization_owner_membership();

CREATE OR REPLACE FUNCTION auth_enforce_user_personal_membership()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM memberships
        WHERE user_id = NEW.id
          AND role = 'OWNER'
          AND (NEW.personal_account_id IS NULL OR account_id <> NEW.personal_account_id)
    ) THEN
        RAISE EXCEPTION 'A user OWNER membership must match users.personal_account_id';
    END IF;

    IF NEW.personal_account_id IS NOT NULL
       AND NOT EXISTS (
           SELECT 1
           FROM memberships
           WHERE user_id = NEW.id
             AND account_id = NEW.personal_account_id
             AND role = 'OWNER'
             AND status = 'ACTIVE'
       ) THEN
        RAISE EXCEPTION 'A PERSONAL account must have an ACTIVE OWNER membership';
    END IF;

    RETURN NULL;
END;
$$;

CREATE CONSTRAINT TRIGGER trg_users_personal_membership
    AFTER INSERT OR UPDATE ON users
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW
    EXECUTE FUNCTION auth_enforce_user_personal_membership();

CREATE OR REPLACE FUNCTION auth_enforce_personal_account_membership()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    PERFORM auth_assert_personal_account_membership(NEW.id);
    RETURN NULL;
END;
$$;

CREATE CONSTRAINT TRIGGER trg_accounts_personal_membership
    AFTER INSERT OR UPDATE ON accounts
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW
    EXECUTE FUNCTION auth_enforce_personal_account_membership();

CREATE OR REPLACE FUNCTION auth_validate_account_type_change()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF NEW.type = OLD.type THEN
        RETURN NEW;
    END IF;

    IF (NEW.type <> 'PERSONAL' AND EXISTS (
            SELECT 1 FROM users WHERE personal_account_id = NEW.id
        ))
       OR EXISTS (
            SELECT 1
            FROM memberships
            WHERE account_id = NEW.id
              AND (
                  (NEW.type = 'PERSONAL' AND role <> 'OWNER')
                  OR (NEW.type = 'ORGANIZATION' AND role = 'OWNER')
              )
        )
       OR (NEW.type <> 'ORGANIZATION' AND EXISTS (
            SELECT 1 FROM organizations WHERE account_id = NEW.id
        ))
       OR (NEW.type <> 'ORGANIZATION' AND EXISTS (
            SELECT 1 FROM invitations WHERE account_id = NEW.id
        )) THEN
        RAISE EXCEPTION 'Account type cannot change while incompatible records exist';
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_accounts_type_change
    BEFORE UPDATE OF type ON accounts
    FOR EACH ROW
    EXECUTE FUNCTION auth_validate_account_type_change();
