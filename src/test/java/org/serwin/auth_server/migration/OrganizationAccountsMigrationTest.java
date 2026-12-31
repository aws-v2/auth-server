package org.serwin.auth_server.migration;

import org.hibernate.SessionFactory;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.serwin.auth_server.entities.Account;
import org.serwin.auth_server.entities.User;
import org.serwin.auth_server.entities.org.OrgInvitation;
import org.serwin.auth_server.entities.org.Membership;
import org.serwin.auth_server.entities.org.Organization;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Testcontainers(disabledWithoutDocker = true)
@TestInstance(TestInstance.Lifecycle.PER_METHOD)
class OrganizationAccountsMigrationTest {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:17");

    private String schema;

    @BeforeEach
    void createTestSchema() {
        schema = "account_test_" + UUID.randomUUID().toString().replace("-", "");
    }

    @AfterEach
    void dropTestSchema() throws SQLException {
        try (Connection connection = openConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    void migrationsApplyToAnEmptyDatabase() throws SQLException {
        migrateAll();

        try (Connection connection = openConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(
                     "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = '" + schema + "'")) {
            assertThat(resultSet.next()).isTrue();
            assertThat(resultSet.getInt(1)).isGreaterThanOrEqualTo(5);
        }
    }

    @Test
    void migrationBackfillsOnePersonalAccountAndOwnerMembershipPerExistingUser() throws SQLException {
        migrateTestBaseline();
        UUID verifiedUserId = UUID.randomUUID();
        UUID unverifiedUserId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.of(2024, 4, 5, 6, 7);
        insertLegacyUser(verifiedUserId, "verified@example.com", true, createdAt);
        insertLegacyUser(unverifiedUserId, "unverified@example.com", false, createdAt);

        migrateProductionMigrations();

        try (Connection connection = openConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("""
                     SELECT COUNT(*)
                     FROM users u
                     JOIN accounts a ON a.id = u.personal_account_id
                     JOIN memberships m
                       ON m.account_id = a.id
                      AND m.user_id = u.id
                     WHERE a.type = 'PERSONAL'
                       AND a.status = 'ACTIVE'
                       AND m.role = 'OWNER'
                       AND m.status = 'ACTIVE'
                       AND m.joined_at = u.created_at AT TIME ZONE current_setting('TIMEZONE')
                     """)) {
            assertThat(resultSet.next()).isTrue();
            assertThat(resultSet.getInt(1)).isEqualTo(2);
        }

        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT email_verified_at FROM users WHERE id = ?")) {
            statement.setObject(1, verifiedUserId);
            try (ResultSet resultSet = statement.executeQuery()) {
                assertThat(resultSet.next()).isTrue();
                assertThat(resultSet.getTimestamp(1)).isNotNull();
            }

            statement.setObject(1, unverifiedUserId);
            try (ResultSet resultSet = statement.executeQuery()) {
                assertThat(resultSet.next()).isTrue();
                assertThat(resultSet.getTimestamp(1)).isNull();
            }
        }
    }

    @Test
    void lowercasedEmailMustBeUnique() throws SQLException {
        migrateAll();
        insertUser(UUID.randomUUID(), "Mike@x.com", false);

        assertThrows(SQLException.class, () -> insertUser(UUID.randomUUID(), "mike@x.com", false));
    }

    @Test
    void migrationRejectsExistingCaseInsensitiveEmailDuplicatesWithClearMessage() throws SQLException {
        migrateTestBaseline();
        insertLegacyUser(UUID.randomUUID(), "duplicate@example.com", false, LocalDateTime.now());
        insertLegacyUser(UUID.randomUUID(), "DUPLICATE@example.com", false, LocalDateTime.now());

        assertThatThrownBy(this::migrateProductionMigrations)
                .rootCause()
                .hasMessageContaining("Cannot create uq_users_email_lower")
                .hasMessageContaining("Resolve duplicates");
    }

    @Test
    void hibernateUpdateDoesNotChangeTheMigratedAccountSchema() throws SQLException {
        migrateAll();
        List<String> before = accountSchemaSnapshot();

        Map<String, Object> settings = Map.of(
                "hibernate.connection.driver_class", "org.postgresql.Driver",
                "hibernate.connection.url", POSTGRES.getJdbcUrl() + "&currentSchema=" + schema,
                "hibernate.connection.username", POSTGRES.getUsername(),
                "hibernate.connection.password", POSTGRES.getPassword(),
                "hibernate.dialect", "org.hibernate.dialect.PostgreSQLDialect",
                "hibernate.hbm2ddl.auto", "update",
                "hibernate.show_sql", "false"
        );
        StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
                .applySettings(settings)
                .build();
        try {
            MetadataSources metadataSources = new MetadataSources(registry)
                    .addAnnotatedClass(User.class)
                    .addAnnotatedClass(Account.class)
                    .addAnnotatedClass(Organization.class)
                    .addAnnotatedClass(Membership.class)
                    .addAnnotatedClass(OrgInvitation.class);
            try (SessionFactory ignored = metadataSources.buildMetadata().buildSessionFactory()) {
                assertThat(accountSchemaSnapshot()).isEqualTo(before);
            }
        } finally {
            StandardServiceRegistryBuilder.destroy(registry);
        }
    }

    @Test
    void onlyOnePendingInvitationPerAccountAndEmailIsAllowed() throws SQLException {
        migrateAll();
        UUID inviter = insertUser(UUID.randomUUID(), "inviter@example.com", false);
        UUID accountId = createOrganization(UUID.randomUUID(), inviter);
        String firstTokenHash = "a".repeat(64);
        UUID firstInvitation = insertInvitation(
                accountId, "invitee@example.com", firstTokenHash, inviter, "PENDING");

        assertThrows(SQLException.class, () -> insertInvitation(
                accountId, "invitee@example.com", "b".repeat(64), inviter, "PENDING"));

        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE invitations SET status = 'REVOKED' WHERE id = ?")) {
            statement.setObject(1, firstInvitation);
            statement.executeUpdate();
        }

        insertInvitation(accountId, "invitee@example.com", "c".repeat(64), inviter, "PENDING");
    }

    @Test
    void invitationTokenHashMustBeUnique() throws SQLException {
        migrateAll();
        UUID inviter = insertUser(UUID.randomUUID(), "inviter@example.com", false);
        UUID accountId = createOrganization(UUID.randomUUID(), inviter);
        String tokenHash = "d".repeat(64);
        insertInvitation(accountId, "first@example.com", tokenHash, inviter, "PENDING");

        assertThrows(SQLException.class, () -> insertInvitation(
                accountId, "second@example.com", tokenHash, inviter, "REVOKED"));
    }

    @Test
    void organizationOwnerMembershipCannotBeDeletedDeactivatedOrDemoted() throws SQLException {
        migrateAll();
        UUID ownerId = insertUser(UUID.randomUUID(), "owner@example.com", false);
        UUID accountId = createOrganization(UUID.randomUUID(), ownerId);

        assertThrows(SQLException.class, () -> executeMembershipChange(
                "DELETE FROM memberships WHERE account_id = ? AND user_id = ?", accountId, ownerId));
        assertThrows(SQLException.class, () -> executeMembershipChange(
                "UPDATE memberships SET role = 'ORG_STAFF' WHERE account_id = ? AND user_id = ?",
                accountId, ownerId));
        assertThrows(SQLException.class, () -> executeMembershipChange(
                "UPDATE memberships SET status = 'REMOVED', removed_at = CURRENT_TIMESTAMP "
                        + "WHERE account_id = ? AND user_id = ?",
                accountId, ownerId));
    }

    @Test
    void lastActiveOrganizationAdminCannotBeRemovedOrDemotedButOneOfTwoCan() throws SQLException {
        migrateAll();
        UUID firstAdmin = insertUser(UUID.randomUUID(), "admin-one@example.com", false);
        UUID secondAdmin = insertUser(UUID.randomUUID(), "admin-two@example.com", false);
        UUID accountId = createOrganizationAccountWithoutOrganizationRow(firstAdmin);

        assertThrows(SQLException.class, () -> executeMembershipChange(
                "DELETE FROM memberships WHERE account_id = ? AND user_id = ?", accountId, firstAdmin));
        assertThrows(SQLException.class, () -> executeMembershipChange(
                "UPDATE memberships SET role = 'ORG_STAFF' WHERE account_id = ? AND user_id = ?",
                accountId, firstAdmin));

        insertOrganizationAdmin(accountId, secondAdmin);
        executeMembershipChange(
                "UPDATE memberships SET role = 'ORG_STAFF' WHERE account_id = ? AND user_id = ?",
                accountId, firstAdmin);
        executeMembershipChange(
                "DELETE FROM memberships WHERE account_id = ? AND user_id = ?", accountId, firstAdmin);

        assertThat(countActiveAdmins(accountId)).isEqualTo(1);
    }

    @Test
    void personalAccountAndOrganizationMembershipConstraintsAreEnforced() throws SQLException {
        migrateTestBaseline();
        UUID userId = UUID.randomUUID();
        insertLegacyUser(userId, "personal@example.com", false, LocalDateTime.now().minusDays(1));
        migrateProductionMigrations();
        UUID personalAccountId = getPersonalAccountId(userId);
        UUID secondPersonalAccountId = UUID.randomUUID();

        assertThrows(SQLException.class, () -> executeMembershipChange(
                "DELETE FROM memberships WHERE account_id = ? AND user_id = ?",
                personalAccountId, userId));
        assertThrows(SQLException.class, () -> executeMembershipChange(
                "UPDATE memberships SET status = 'REMOVED', removed_at = CURRENT_TIMESTAMP "
                        + "WHERE account_id = ? AND user_id = ?",
                personalAccountId, userId));
        assertThrows(SQLException.class, () -> createSecondPersonalOwner(
                secondPersonalAccountId, userId));

        UUID otherUser = insertUser(UUID.randomUUID(), "other@example.com", false);
        assertThrows(SQLException.class, () -> updatePersonalAccountId(otherUser, personalAccountId));

        UUID organizationAccountId = createOrganizationAccountWithoutOrganizationRow(
                insertUser(UUID.randomUUID(), "org-user@example.com", false));
        assertThrows(SQLException.class, () -> updatePersonalAccountId(userId, organizationAccountId));
        assertThrows(SQLException.class, () -> insertMembership(
                organizationAccountId, userId, "OWNER", "ACTIVE"));

        assertThat(personalAccountId).isNotNull();
    }

    private void migrateAll() {
        migrateTestBaseline();
        migrateProductionMigrations();
    }

    private void migrateTestBaseline() {
        flyway("classpath:db/test-migration").migrate();
    }

    private void migrateProductionMigrations() {
        flyway("classpath:db/test-migration,classpath:db/migration").migrate();
    }

    private Flyway flyway(String locations) {
        return Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .schemas(schema)
                .defaultSchema(schema)
                .locations(locations.split(","))
                .load();
    }

    private Connection openConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        try (Statement statement = connection.createStatement()) {
            statement.execute("SET search_path TO " + schema);
        }
        return connection;
    }

    private void insertLegacyUser(
            UUID id,
            String email,
            boolean emailVerified,
            LocalDateTime createdAt
    ) throws SQLException {
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     INSERT INTO users (id, email, password, email_verified, created_at, billing_verified)
                     VALUES (?, ?, 'hash', ?, ?, FALSE)
                     """)) {
            statement.setObject(1, id);
            statement.setString(2, email);
            statement.setBoolean(3, emailVerified);
            statement.setObject(4, createdAt);
            statement.executeUpdate();
        }
    }

    private UUID insertUser(UUID id, String email, boolean emailVerified) throws SQLException {
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     INSERT INTO users
                         (id, email, password, email_verified, billing_verified, billing_cycle, next_billing_at)
                     VALUES (?, ?, 'hash', ?, FALSE, 'WEEKLY', CURRENT_TIMESTAMP)
                     """)) {
            statement.setObject(1, id);
            statement.setString(2, email);
            statement.setBoolean(3, emailVerified);
            statement.executeUpdate();
            return id;
        }
    }

    private UUID createOrganization(UUID organizationId, UUID ownerId) throws SQLException {
        UUID accountId = UUID.randomUUID();
        try (Connection connection = openConnection()) {
            connection.setAutoCommit(false);
            insertAccount(connection, accountId, "ORGANIZATION");
            try (PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO organizations
                        (id, account_id, owner_user_id, name, slug)
                    VALUES (?, ?, ?, 'Example Org', ?)
                    """)) {
                statement.setObject(1, organizationId);
                statement.setObject(2, accountId);
                statement.setObject(3, ownerId);
                statement.setString(4, "org-" + organizationId.toString().substring(0, 8));
                statement.executeUpdate();
            }
            insertMembership(connection, accountId, ownerId, "ORG_ADMIN", "ACTIVE");
            connection.commit();
        }
        return accountId;
    }

    private UUID createOrganizationAccountWithoutOrganizationRow(UUID adminId) throws SQLException {
        UUID accountId = UUID.randomUUID();
        try (Connection connection = openConnection()) {
            connection.setAutoCommit(false);
            insertAccount(connection, accountId, "ORGANIZATION");
            insertMembership(connection, accountId, adminId, "ORG_ADMIN", "ACTIVE");
            connection.commit();
        }
        return accountId;
    }

    private void insertOrganizationAdmin(UUID accountId, UUID adminId) throws SQLException {
        try (Connection connection = openConnection()) {
            connection.setAutoCommit(false);
            insertMembership(connection, accountId, adminId, "ORG_ADMIN", "ACTIVE");
            connection.commit();
        }
    }

    private void insertMembership(
            UUID accountId,
            UUID userId,
            String role,
            String status
    ) throws SQLException {
        try (Connection connection = openConnection()) {
            insertMembership(connection, accountId, userId, role, status);
        }
    }

    private void createSecondPersonalOwner(UUID accountId, UUID userId) throws SQLException {
        try (Connection connection = openConnection()) {
            connection.setAutoCommit(false);
            insertAccount(connection, accountId, "PERSONAL");
            insertMembership(connection, accountId, userId, "OWNER", "ACTIVE");
            connection.commit();
        }
    }

    private void insertAccount(Connection connection, UUID accountId, String type) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO accounts (id, type, status) VALUES (?, ?, 'ACTIVE')")) {
            statement.setObject(1, accountId);
            statement.setString(2, type);
            statement.executeUpdate();
        }
    }

    private void insertMembership(
            Connection connection,
            UUID accountId,
            UUID userId,
            String role,
            String status
    ) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO memberships (id, account_id, user_id, role, status, joined_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """)) {
            statement.setObject(1, UUID.randomUUID());
            statement.setObject(2, accountId);
            statement.setObject(3, userId);
            statement.setString(4, role);
            statement.setString(5, status);
            statement.setTimestamp(6, Timestamp.from(Instant.now()));
            statement.executeUpdate();
        }
    }

    private UUID insertInvitation(
            UUID accountId,
            String email,
            String tokenHash,
            UUID inviterId,
            String status
    ) throws SQLException {
        UUID invitationId = UUID.randomUUID();
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     INSERT INTO invitations
                         (id, account_id, email, role, token_hash, status, expires_at, invited_by)
                     VALUES (?, ?, ?, 'ORG_STAFF', ?, ?, ?, ?)
                     """)) {
            statement.setObject(1, invitationId);
            statement.setObject(2, accountId);
            statement.setString(3, email);
            statement.setString(4, tokenHash);
            statement.setString(5, status);
            statement.setTimestamp(6, Timestamp.from(Instant.now().plusSeconds(3600)));
            statement.setObject(7, inviterId);
            statement.executeUpdate();
        }
        return invitationId;
    }

    private void executeMembershipChange(String sql, UUID accountId, UUID userId) throws SQLException {
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, accountId);
            statement.setObject(2, userId);
            statement.executeUpdate();
        }
    }

    private void updatePersonalAccountId(UUID userId, UUID accountId) throws SQLException {
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE users SET personal_account_id = ? WHERE id = ?")) {
            statement.setObject(1, accountId);
            statement.setObject(2, userId);
            statement.executeUpdate();
        }
    }

    private UUID getPersonalAccountId(UUID userId) throws SQLException {
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT personal_account_id FROM users WHERE id = ?")) {
            statement.setObject(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                assertThat(resultSet.next()).isTrue();
                return resultSet.getObject(1, UUID.class);
            }
        }
    }

    private long countActiveAdmins(UUID accountId) throws SQLException {
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT COUNT(*) FROM memberships
                     WHERE account_id = ? AND role = 'ORG_ADMIN' AND status = 'ACTIVE'
                     """)) {
            statement.setObject(1, accountId);
            try (ResultSet resultSet = statement.executeQuery()) {
                assertThat(resultSet.next()).isTrue();
                return resultSet.getLong(1);
            }
        }
    }

    private List<String> accountSchemaSnapshot() throws SQLException {
        List<String> snapshot = new ArrayList<>();
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT table_name, column_name, data_type, udt_name, is_nullable,
                            COALESCE(character_maximum_length, 0), COALESCE(column_default, '')
                     FROM information_schema.columns
                     WHERE table_schema = ?
                       AND table_name IN ('users', 'accounts', 'organizations', 'memberships', 'invitations')
                     ORDER BY table_name, ordinal_position
                     """)) {
            statement.setString(1, schema);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    snapshot.add(String.join("|",
                            resultSet.getString(1),
                            resultSet.getString(2),
                            resultSet.getString(3),
                            resultSet.getString(4),
                            resultSet.getString(5),
                            resultSet.getString(6),
                            resultSet.getString(7)));
                }
            }
        }

        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT indexname, indexdef
                     FROM pg_indexes
                     WHERE schemaname = ?
                       AND tablename IN ('users', 'accounts', 'organizations', 'memberships', 'invitations')
                     ORDER BY indexname
                     """)) {
            statement.setString(1, schema);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    snapshot.add("index|" + resultSet.getString(1) + "|" + resultSet.getString(2));
                }
            }
        }

        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT relation.relname, constraint_row.conname, constraint_row.contype,
                            pg_get_constraintdef(constraint_row.oid)
                     FROM pg_constraint constraint_row
                     JOIN pg_class relation ON relation.oid = constraint_row.conrelid
                     JOIN pg_namespace namespace ON namespace.oid = relation.relnamespace
                     WHERE namespace.nspname = ?
                       AND relation.relname IN ('users', 'accounts', 'organizations', 'memberships', 'invitations')
                     ORDER BY relation.relname, constraint_row.conname
                     """)) {
            statement.setString(1, schema);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    snapshot.add("constraint|" + resultSet.getString(1) + "|" + resultSet.getString(2)
                            + "|" + resultSet.getString(3) + "|" + resultSet.getString(4));
                }
            }
        }

        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT relation.relname, trigger_row.tgname, pg_get_triggerdef(trigger_row.oid)
                     FROM pg_trigger trigger_row
                     JOIN pg_class relation ON relation.oid = trigger_row.tgrelid
                     JOIN pg_namespace namespace ON namespace.oid = relation.relnamespace
                     WHERE namespace.nspname = ?
                       AND NOT trigger_row.tgisinternal
                       AND relation.relname IN ('users', 'accounts', 'organizations', 'memberships', 'invitations')
                     ORDER BY relation.relname, trigger_row.tgname
                     """)) {
            statement.setString(1, schema);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    snapshot.add("trigger|" + resultSet.getString(1) + "|" + resultSet.getString(2)
                            + "|" + resultSet.getString(3));
                }
            }
        }
        return snapshot;
    }
}
