package org.serwin.auth_server.repository.org.databases;

import java.util.List;
import java.util.UUID;

import org.serwin.auth_server.entities.org.database.DatabaseBackup;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DatabaseBackupRepository extends JpaRepository<DatabaseBackup, UUID> {

    List<DatabaseBackup> findTop10ByDatabaseIdOrderByCreatedAtDesc(UUID databaseId);
}
